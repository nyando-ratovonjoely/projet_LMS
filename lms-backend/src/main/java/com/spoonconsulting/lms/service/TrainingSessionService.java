package com.spoonconsulting.lms.service;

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        checkDates(request);
        checkMaxParticipants(request, training);
        checkVenueAndLink(request);
        checkTrainers(request.trainerIds());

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

    // ---------- RÈGLES MÉTIER ----------

    // Règle 1 : la formation doit exister et être publiée
    private Training checkTraining(Long trainingId) {
        Training training = trainingRepository.findById(trainingId)
                .orElseThrow(() -> new BusinessException("La formation choisie n'existe pas"));
        if (!statusHistoryService.getTrainingStatusCode(trainingId).equals("PUBLISHED")) {
            throw new BusinessException("Seules les formations publiées peuvent avoir des sessions");
        }
        return training;
    }

    // Règle 2 : date de fin ≥ date de début
    private void checkDates(SessionRequest request) {
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("La date de fin doit être égale ou postérieure à la date de début");
        }
    }

    // Règle 3 : pas plus de places que la formation n'en prévoit
    private void checkMaxParticipants(SessionRequest request, Training training) {
        if (request.maxParticipants() != null && training.getMaxParticipants() != null
                && request.maxParticipants() > training.getMaxParticipants()) {
            throw new BusinessException("Cette formation est limitée à "
                    + training.getMaxParticipants() + " participants");
        }
    }

    // Règles 4 et 5 : lieu (présentiel / hybride) et lien (virtuel / hybride)
    private void checkVenueAndLink(SessionRequest request) {
        String mode = referenceDataService.getCode("deliveryModes", request.deliveryModeId());

        if (isInPerson(mode)) {
            if (request.countryId() == null || request.roomId() == null) {
                throw new BusinessException("Le pays et la salle sont obligatoires en présentiel ou en hybride");
            }
            Room room = roomRepository.findById(request.roomId())
                    .orElseThrow(() -> new BusinessException("La salle choisie n'existe pas"));
            if (!room.getCountryId().equals(request.countryId())) {
                throw new BusinessException("La salle choisie ne se trouve pas dans ce pays");
            }
            if (room.getCapacity() != null && request.maxParticipants() != null
                    && request.maxParticipants() > room.getCapacity()) {
                throw new BusinessException("La salle « " + room.getName() + " » ne peut accueillir que "
                        + room.getCapacity() + " participants");
            }
        }

        if (isOnline(mode) && (request.meetingLink() == null || request.meetingLink().isBlank())) {
            throw new BusinessException("Le lien de réunion est obligatoire pour une session virtuelle ou hybride");
        }
    }

    // Règle 6 : chaque formateur doit exister et être actif
    private void checkTrainers(List<Long> trainerIds) {
        if (trainerIds == null) {
            return;
        }
        for (Long trainerId : trainerIds) {
            Trainer trainer = trainerRepository.findById(trainerId)
                    .orElseThrow(() -> new BusinessException("Le formateur " + trainerId + " n'existe pas"));
            if (!statusHistoryService.isTrainerActive(trainerId)) {
                throw new BusinessException("Le formateur " + trainer.getFirstName() + " "
                        + trainer.getLastName() + " est désactivé");
            }
        }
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
}