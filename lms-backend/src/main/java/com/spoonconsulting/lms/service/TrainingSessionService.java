package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.session.SessionDetailDto;
import com.spoonconsulting.lms.dto.session.SessionListDto;
import com.spoonconsulting.lms.dto.session.SessionRequest;
import com.spoonconsulting.lms.entity.Room;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingSession;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.RoomRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TrainingSessionService {

    private final TrainingSessionRepository sessionRepository;
    private final TrainingRepository trainingRepository;
    private final TrainerRepository trainerRepository;
    private final RoomRepository roomRepository;
    private final ReferenceDataService referenceDataService;
    private final StatusHistoryService statusHistoryService;
    private final AuditService auditService;
    private final SessionListViewRepository sessionListViewRepository;


    // Liste de toutes les sessions (via la vue v_session_list)
    @Transactional(readOnly = true)
    public List<SessionListDto> getAll() {
        List<SessionListDto> result = new ArrayList<>();
        for (SessionListView view : sessionListViewRepository.findAllByOrderByStartDateDesc()) {
            result.add(SessionListDto.from(view));
        }
        return result;
    }

    // Création d'une session (au statut PLANNED), avec historique
    @Transactional
    public Long create(SessionRequest request) {
        // 1. Règles métier
        Training training = checkTraining(request.trainingId());
        checkStartDateNotPast(request);
        checkDates(request);
        checkMaxParticipants(request, training);
        checkVenueAndLink(request);
        checkTrainers(request.trainerIds());
        checkRoomAndTrainersAreFree(null, request);

        // 2. Remplir la session
        TrainingSession session = new TrainingSession();
        copyFields(session, request);

        // 3. Enregistrer
        TrainingSession saved = sessionRepository.save(session);

        // 4. Statut de départ : PLANNED
        statusHistoryService.changeSessionStatus(saved.getId(), "PLANNED");

        // 5. Historique du contenu
        auditService.logCreate(AuditedEntity.TRAINING_SESSION, saved.getId(), snapshot(saved));

        return saved.getId();
    }

    // ---------- DÉTAIL ET MODIFICATION ----------

    // Détail d'une session (erreur 404 si elle n'existe pas)
    @Transactional(readOnly = true)
    public SessionDetailDto getById(Long id) {
        TrainingSession session = findSession(id);
        return SessionDetailDto.from(session, statusHistoryService.getSessionStatusCode(id));
    }

    // Modification d'une session planifiée, avec historique
    @Transactional
    public void update(Long id, SessionRequest request) {
        TrainingSession session = findSession(id);

        // Règle : seule une session planifiée peut être modifiée
        if (!statusHistoryService.getSessionStatusCode(id).equals("PLANNED")) {
            throw new BusinessException("Only a planned session (PLANNED) can be modified");
        }

        // Règle : la formation d'une session ne change pas
        if (!request.trainingId().equals(session.getTrainingId())) {
            throw new BusinessException("The training of a session cannot be changed");
        }

        // Mêmes règles qu'à la création
        Training training = trainingRepository.findById(session.getTrainingId())
                .orElseThrow(() -> new BusinessException("The training of this session no longer exists"));
        checkStartDateNotPast(request);
        checkDates(request);
        checkMaxParticipants(request, training);
        checkVenueAndLink(request);
        checkTrainers(request.trainerIds());
        checkRoomAndTrainersAreFree(id, request);

        // Photo avant → modification → photo après + historique
        Map<String, String> before = snapshot(session);
        copyFields(session, request);
        sessionRepository.save(session);
        auditService.logUpdate(AuditedEntity.TRAINING_SESSION, id, before, snapshot(session));
    }

    // Retire un formateur d'une session planifiée, avec historique (même photo que la modification)
    // Utilisé par la désactivation d'une entreprise (CompanyService)
    @Transactional
    public void removeTrainer(Long sessionId, Long trainerId) {
        TrainingSession session = findSession(sessionId);

        // Règle : seule une session planifiée change de formateurs
        if (!statusHistoryService.getSessionStatusCode(sessionId).equals("PLANNED")) {
            throw new BusinessException("Trainers can only be removed from a planned session (PLANNED)");
        }
        if (!session.getTrainerIds().contains(trainerId)) {
            throw new BusinessException("This trainer is not assigned to this session");
        }

        Map<String, String> before = snapshot(session);
        session.getTrainerIds().remove(trainerId);
        sessionRepository.save(session);
        auditService.logUpdate(AuditedEntity.TRAINING_SESSION, sessionId, before, snapshot(session));
    }

    // ---------- ANNULATION ----------

    // Annule une session (planifiée ou en cours), avec un motif obligatoire
    @Transactional
    public void cancel(Long id, String reason) {
        findSession(id);   // erreur 404 si elle n'existe pas

        String status = statusHistoryService.getSessionStatusCode(id);

        // Règle : une session terminée ou déjà annulée ne peut pas être annulée
        if (status.equals("COMPLETED")) {
            throw new BusinessException("A completed session cannot be cancelled");
        }
        if (status.equals("CANCELLED")) {
            throw new BusinessException("This session is already cancelled");
        }

        // Le motif est enregistré avec le changement de statut
        statusHistoryService.changeSessionStatus(id, "CANCELLED", reason.trim());
    }

    // Replanifie une session annulée (CANCELLED → PLANNED), autant de fois que nécessaire
    @Transactional
    public void replan(Long id) {
        TrainingSession session = findSession(id);

        // Règle 1 : seule une session annulée peut être replanifiée
        if (!statusHistoryService.getSessionStatusCode(id).equals("CANCELLED")) {
            throw new BusinessException("Only a cancelled session can be replanned");
        }

        // Règle 2 : sa formation doit être encore publiée
        if (!statusHistoryService.getTrainingStatusCode(session.getTrainingId()).equals("PUBLISHED")) {
            throw new BusinessException("Cannot replan: the training of this session is no longer published");
        }

        // Règle 3 : sa date de début ne doit pas être déjà passée (les dates ne sont pas changées ici)
        checkStartDateNotPassed(session);

        // Règle 4 : sa salle et ses formateurs ne sont pas pris entre-temps par une autre session
        checkRoomIsFree(id, session.getRoomId(), session.getStartDate(), session.getEndDate());
        checkTrainersAreFree(id, session.getTrainerIds(), session.getStartDate(), session.getEndDate());

        statusHistoryService.changeSessionStatus(id, "PLANNED");
    }

    // ---------- STATUTS AUTOMATIQUES (selon les dates) ----------

    // Commentaire des changements faits par le système (sans admin)
    public static final String AUTOMATIC_COMMENT = "Automatic update (dates)";

    // Met à jour les statuts selon les dates ; renvoie le nombre de changements.
    // CANCELLED et COMPLETED ne changent jamais.
    @Transactional
    public int updateStatusesFromDates(LocalDate today) {
        int changes = 0;

        // 1. IN_PROGRESS dont la fin est passée → COMPLETED
        //    (traitées d'abord : une session qui passe en IN_PROGRESS à l'étape 2 n'est pas relue ici)
        for (SessionListView session : sessionListViewRepository.findByStatusCode("IN_PROGRESS")) {
            if (isFinished(session, today)) {
                complete(session);
                changes++;
            }
        }

        // 2. PLANNED dont le début est arrivé → IN_PROGRESS, puis COMPLETED si la fin est déjà passée
        for (SessionListView session : sessionListViewRepository.findByStatusCode("PLANNED")) {
            if (hasStarted(session, today)) {
                statusHistoryService.changeSessionStatus(session.getId(), "IN_PROGRESS", AUTOMATIC_COMMENT);
                changes++;
                if (isFinished(session, today)) {
                    complete(session);
                    changes++;
                }
            }
        }
        return changes;
    }

    // Règle : une session a commencé si sa date de début est arrivée (début ≤ aujourd'hui)
    private boolean hasStarted(SessionListView session, LocalDate today) {
        return !session.getStartDate().isAfter(today);
    }

    // Règle : une session est terminée le lendemain de sa date de fin (fin < aujourd'hui)
    private boolean isFinished(SessionListView session, LocalDate today) {
        return session.getEndDate().isBefore(today);
    }

    // Passage automatique en COMPLETED (nouvelle ligne d'historique)
    private void complete(SessionListView session) {
        statusHistoryService.changeSessionStatus(session.getId(), "COMPLETED", AUTOMATIC_COMMENT);
    }

    // ---------- RÈGLES MÉTIER ----------

    // Règle 1 : la formation doit exister et être publiée
    private Training checkTraining(Long trainingId) {
        Training training = trainingRepository.findById(trainingId)
                .orElseThrow(() -> new BusinessException("The selected training does not exist"));
        if (!statusHistoryService.getTrainingStatusCode(trainingId).equals("PUBLISHED")) {
            throw new BusinessException("Only published trainings can have sessions");
        }
        return training;
    }

    // Règle : la date de début ne peut pas être dans le passé (création et modification)
    private void checkStartDateNotPast(SessionRequest request) {
        if (request.startDate().isBefore(LocalDate.now())) {
            throw new BusinessException("The start date cannot be in the past");
        }
    }

    // Règle (replanification) : une session dont le début est déjà passé n'est pas replanifiée.
    // Ses dates ne sont pas modifiées : l'admin crée une nouvelle session.
    private void checkStartDateNotPassed(TrainingSession session) {
        if (session.getStartDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Cannot replan: the start date of this session has already passed. "
                    + "Create a new session instead");
        }
    }

    // Règle 2 : date de fin ≥ date de début
    private void checkDates(SessionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("The end date must be on or after the start date");
        }
    }

    // Règle 3 : pas plus de places que la formation n'en prévoit
    private void checkMaxParticipants(SessionRequest request, Training training) {
        if (request.maxParticipants() != null && training.getMaxParticipants() != null
                && request.maxParticipants() > training.getMaxParticipants()) {
            throw new BusinessException("This training is limited to "
                    + training.getMaxParticipants() + " participants");
        }
    }

    // Règles 4 et 5 : lieu (présentiel / hybride) et lien (virtuel / hybride)
    private void checkVenueAndLink(SessionRequest request) {
        // Le mode doit exister (erreur 400 au lieu de 500)
        referenceDataService.checkExists("deliveryModes", request.deliveryModeId(), "delivery mode");
        String mode = referenceDataService.getCode("deliveryModes", request.deliveryModeId());

        if (isInPerson(mode)) {
            if (request.countryId() == null || request.roomId() == null) {
                throw new BusinessException("Country and room are required for a face-to-face or hybrid session");
            }
            Room room = roomRepository.findById(request.roomId())
                    .orElseThrow(() -> new BusinessException("The selected room does not exist"));
            if (!room.getCountryId().equals(request.countryId())) {
                throw new BusinessException("The selected room is not in this country");
            }
            if (room.getCapacity() != null && request.maxParticipants() != null
                    && request.maxParticipants() > room.getCapacity()) {
                throw new BusinessException("The room \"" + room.getName() + "\" can only hold "
                        + room.getCapacity() + " participants");
            }
        }

        if (isOnline(mode) && (request.meetingLink() == null || request.meetingLink().isBlank())) {
            throw new BusinessException("A meeting link is required for a virtual or hybrid session");
        }
    }

    // Règle 6 : chaque formateur doit exister et être actif
    private void checkTrainers(List<Long> trainerIds) {
        if (trainerIds == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        for (Long trainerId : trainerIds) {
            // Règle : pas deux fois le même formateur
            if (!seen.add(trainerId)) {
                throw new BusinessException("The same trainer cannot be added twice to a session");
            }
            Trainer trainer = trainerRepository.findById(trainerId)
                    .orElseThrow(() -> new BusinessException("The trainer " + trainerId + " does not exist"));
            if (!statusHistoryService.isTrainerActive(trainerId)) {
                throw new BusinessException("The trainer " + trainer.getFirstName() + " "
                        + trainer.getLastName() + " is inactive");
            }
        }
    }

    // Règles 7 et 8 (création, modification) : la salle et les formateurs sont libres sur ces dates.
    // sessionId = null à la création ; sinon la session elle-même est ignorée.
    private void checkRoomAndTrainersAreFree(Long sessionId, SessionRequest request) {
        String mode = referenceDataService.getCode("deliveryModes", request.deliveryModeId());
        Long roomId = isInPerson(mode) ? request.roomId() : null;   // une session virtuelle n'a pas de salle
        checkRoomIsFree(sessionId, roomId, request.startDate(), request.endDate());
        checkTrainersAreFree(sessionId, request.trainerIds(), request.startDate(), request.endDate());
    }

    // Règle 7 : une salle n'est pas réservée deux fois aux mêmes dates
    private void checkRoomIsFree(Long sessionId, Long roomId, LocalDate start, LocalDate end) {
        if (roomId == null) {
            return;
        }
        for (SessionListView other : sessionListViewRepository.findByRoomId(roomId)) {
            if (isOverlapping(other, sessionId, start, end)) {
                throw new BusinessException("The room \"" + other.getRoomName() + "\" is already booked from "
                        + other.getStartDate() + " to " + other.getEndDate()
                        + " (session \"" + other.getTrainingTitle() + "\")");
            }
        }
    }

    // Règle 8 : un formateur n'anime pas deux sessions aux mêmes dates
    private void checkTrainersAreFree(Long sessionId, Collection<Long> trainerIds, LocalDate start, LocalDate end) {
        if (trainerIds == null) {
            return;
        }
        for (Long trainerId : trainerIds) {
            List<Long> sessionIds = sessionRepository.findIdsByTrainerId(trainerId);
            if (sessionIds.isEmpty()) {
                continue;
            }
            for (SessionListView other : sessionListViewRepository.findByIdInOrderByStartDateDesc(sessionIds)) {
                if (isOverlapping(other, sessionId, start, end)) {
                    Trainer trainer = trainerRepository.findById(trainerId)
                            .orElseThrow(() -> new BusinessException("The trainer " + trainerId + " does not exist"));
                    throw new BusinessException("The trainer " + trainer.getFirstName() + " " + trainer.getLastName()
                            + " already leads a session from " + other.getStartDate() + " to " + other.getEndDate()
                            + " (session \"" + other.getTrainingTitle() + "\")");
                }
            }
        }
    }

    // Deux sessions se chevauchent si chacune commence au plus tard le dernier jour de l'autre.
    // La session elle-même (modification, replanification) et les sessions annulées sont ignorées.
    private boolean isOverlapping(SessionListView other, Long sessionId, LocalDate start, LocalDate end) {
        if (other.getId().equals(sessionId) || "CANCELLED".equals(other.getStatusCode())) {
            return false;
        }
        return !other.getStartDate().isAfter(end) && !other.getEndDate().isBefore(start);
    }

    // ---------- REMPLISSAGE ----------

    // Recopie le formulaire ; le lieu et le lien ne sont gardés que si le mode les utilise
    private void copyFields(TrainingSession session, SessionRequest request) {
        String mode = referenceDataService.getCode("deliveryModes", request.deliveryModeId());

        session.setTrainingId(request.trainingId());
        session.setStartDate(request.startDate());
        session.setEndDate(request.endDate());
        session.setDeliveryModeId(request.deliveryModeId());
        session.setMaxParticipants(request.maxParticipants());
        session.setCountryId(isInPerson(mode) ? request.countryId() : null);
        session.setRoomId(isInPerson(mode) ? request.roomId() : null);
        session.setMeetingLink(isOnline(mode) ? request.meetingLink().trim() : null);

        session.getTrainerIds().clear();
        if (request.trainerIds() != null) {
            session.getTrainerIds().addAll(request.trainerIds());
        }
    }

    // Présentiel ou hybride → un lieu est nécessaire
    private boolean isInPerson(String mode) {
        return mode.equals("FACE_TO_FACE") || mode.equals("HYBRID");
    }

    // Virtuel ou hybride → un lien est nécessaire
    private boolean isOnline(String mode) {
        return mode.equals("VIRTUAL") || mode.equals("HYBRID");
    }

    // ---------- HISTORIQUE ----------

    // "Photo" de la session pour l'historique du contenu
    private Map<String, String> snapshot(TrainingSession session) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("trainingId", AuditService.str(session.getTrainingId()));
        values.put("startDate", AuditService.str(session.getStartDate()));
        values.put("endDate", AuditService.str(session.getEndDate()));
        values.put("deliveryModeId", AuditService.str(session.getDeliveryModeId()));
        values.put("maxParticipants", AuditService.str(session.getMaxParticipants()));
        values.put("meetingLink", session.getMeetingLink());
        values.put("countryId", AuditService.str(session.getCountryId()));
        values.put("roomId", AuditService.str(session.getRoomId()));

        // Formateurs, ex : "2,5" (triés pour pouvoir comparer)
        List<String> trainerIds = new ArrayList<>();
        for (Long trainerId : session.getTrainerIds()) {
            trainerIds.add(trainerId.toString());
        }
        Collections.sort(trainerIds);
        values.put("trainerIds", String.join(",", trainerIds));

        return values;
    }

    // Trouve une session ou lance une erreur 404
    private TrainingSession findSession(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session", id));
    }
}