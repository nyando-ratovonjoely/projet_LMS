package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.ExternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.InternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.InternalTrainerUpdateRequest;
import com.spoonconsulting.lms.dto.trainer.TrainerDetailDto;
import com.spoonconsulting.lms.dto.trainer.TrainerListDto;
import com.spoonconsulting.lms.dto.trainer.TrainerProfileDto;
import com.spoonconsulting.lms.dto.session.SessionListDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.salesforce.SalesforceClient;
import com.spoonconsulting.lms.salesforce.SalesforceEmployee;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TrainerService {

    private final TrainerListViewRepository trainerListViewRepository;
    private final TrainerRepository trainerRepository;
    private final CountryRepository countryRepository;
    private final CompanyRepository companyRepository;
    private final ReferenceDataService referenceDataService;
    private final AuditService auditService;
    private final StatusHistoryService statusHistoryService;
    private final SalesforceClient salesforceClient;
    private final TrainingRepository trainingRepository;
    private final TrainingSessionRepository trainingSessionRepository;
    private final TrainingListViewRepository trainingListViewRepository;
    private final SessionListViewRepository sessionListViewRepository;
    private final TrainingService trainingService;
    private final TrainingSessionService trainingSessionService;

    // Délai de prévenance : une session qui a lieu entre aujourd'hui et aujourd'hui + N jours
    // bloque la désactivation (application.yaml : lms.trainers.deactivation-notice-days)
    @Value("${lms.trainers.deactivation-notice-days}")
    private int noticeDays;

    // ---------- LECTURE ----------

    // Liste de tous les formateurs (via la vue v_trainer_list)
    @Transactional(readOnly = true)
    public List<TrainerListDto> getAll() {
        List<TrainerListDto> result = new ArrayList<>();
        for (TrainerListView view : trainerListViewRepository.findAllByOrderByLastNameAscFirstNameAsc()) {
            result.add(TrainerListDto.from(view));
        }
        return result;
    }

    // Détail d'un formateur (erreur 404 s'il n'existe pas)
    @Transactional(readOnly = true)
    public TrainerDetailDto getById(Long id) {
        return TrainerDetailDto.from(findTrainer(id), statusHistoryService.isTrainerActive(id));
    }

    // Fiche d'un formateur : informations (v_trainer_list), formations et sessions où il est affecté
    @Transactional(readOnly = true)
    public TrainerProfileDto getProfile(Long id) {
        TrainerListView trainer = trainerListViewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer", id));

        // Formations affectées (table training_trainer), lues dans la vue v_training_list
        List<TrainingListDto> trainings = new ArrayList<>();
        List<Long> trainingIds = trainingRepository.findIdsByTrainerId(id);
        for (TrainingListView view : trainingListViewRepository.findByIdInOrderByTitleAsc(trainingIds)) {
            trainings.add(TrainingListDto.from(view));
        }

        // Sessions affectées (table session_trainer), lues dans la vue v_session_list
        List<SessionListDto> sessions = new ArrayList<>();
        List<Long> sessionIds = trainingSessionRepository.findIdsByTrainerId(id);
        for (SessionListView view : sessionListViewRepository.findByIdInOrderByStartDateDesc(sessionIds)) {
            sessions.add(SessionListDto.from(view));
        }

        return new TrainerProfileDto(TrainerListDto.from(trainer), trainings, sessions);
    }

    // ---------- FORMATEUR EXTERNE ----------

    // Création d'un formateur externe, avec historique
    @Transactional
    public TrainerDetailDto createExternal(ExternalTrainerRequest request) {
        // 1. Règles métier
        checkEmailIsFree(request.email(), null);
        checkCountry(request.countryId());
        checkCompany(request.companyId(), null);

        // 2. Remplir le nouveau formateur
        Trainer trainer = new Trainer();
        trainer.setTrainerTypeId(externalTypeId());
        copyFields(trainer, request);

        // 3. Enregistrer
        Trainer saved = trainerRepository.save(trainer);

        // 4. Historique : toutes les valeurs de départ
        auditService.logCreate(AuditedEntity.TRAINER, saved.getId(), snapshot(saved));

        // Statut de départ : ACTIVE (première ligne de l'historique des statuts)
        statusHistoryService.changeTrainerStatus(saved.getId(), "ACTIVE");

        return TrainerDetailDto.from(saved, true);
    }

    // Modification d'un formateur externe, avec historique des champs modifiés
    @Transactional
    public TrainerDetailDto updateExternal(Long id, ExternalTrainerRequest request) {
        // 1. Trouver le formateur, et vérifier que c'est bien un externe
        Trainer trainer = findTrainer(id);
        if (!trainer.getTrainerTypeId().equals(externalTypeId())) {
            throw new BusinessException("Internal trainers are managed in Salesforce: only their specialty can be changed");
        }

        // 2. Règles métier
        checkEmailIsFree(request.email(), id);
        checkCountry(request.countryId());
        checkCompany(request.companyId(), trainer.getCompanyId());

        // 3. Photo avant, modification, photo après
        Map<String, String> before = snapshot(trainer);
        copyFields(trainer, request);
        trainerRepository.save(trainer);
        Map<String, String> after = snapshot(trainer);

        // 4. Historique : seulement les champs modifiés
        auditService.logUpdate(AuditedEntity.TRAINER, trainer.getId(), before, after);

        return TrainerDetailDto.from(trainer, statusHistoryService.isTrainerActive(id));
    }

    // ---------- FORMATEUR INTERNE (employé lu dans Salesforce) ----------

    // Employés actifs de Salesforce qui ne sont pas encore formateurs (quel que soit leur statut)
    public List<SalesforceEmployee> getInternalCandidates() {
        Set<String> alreadyTrainers = new HashSet<>(trainerRepository.findAllSalesforceEmployeeIds());
        List<SalesforceEmployee> result = new ArrayList<>();
        for (SalesforceEmployee employee : salesforceClient.findActiveEmployees()) {
            if (!alreadyTrainers.contains(employee.salesforceId())) {
                result.add(employee);
            }
        }
        return result;
    }

    // Création d'un formateur interne à partir d'un employé Salesforce, avec historique
    @Transactional
    public TrainerDetailDto createInternal(InternalTrainerRequest request) {
        // 1. On ne fait pas confiance au navigateur : l'employé est relu dans Salesforce
        SalesforceEmployee employee = salesforceClient.findActiveEmployee(request.salesforceEmployeeId().trim());

        // 2. Règles métier
        checkNotAlreadyTrainer(employee);
        checkHasEmail(employee);
        checkEmailIsFree(employee.email(), null);
        Country country = findEmployeeCountry(employee);

        // 3. Remplir le nouveau formateur avec les informations de Salesforce
        Trainer trainer = new Trainer();
        trainer.setTrainerTypeId(internalTypeId());
        trainer.setFirstName(employee.firstName());
        trainer.setLastName(employee.lastName());
        trainer.setEmail(employee.email().trim().toLowerCase());
        trainer.setPhone(truncate(employee.phone(), 30));
        trainer.setCountryId(country.getId());
        trainer.setSpecialty(request.specialty().trim());
        trainer.setCompanyId(null); // un interne n'a pas d'entreprise partenaire
        trainer.setSalesforceEmployeeId(employee.salesforceId());

        // 4. Enregistrer, historique, statut de départ ACTIVE (comme pour un externe)
        Trainer saved = trainerRepository.save(trainer);
        auditService.logCreate(AuditedEntity.TRAINER, saved.getId(), snapshot(saved));
        statusHistoryService.changeTrainerStatus(saved.getId(), "ACTIVE");

        return TrainerDetailDto.from(saved, true);
    }

    // Modification d'un formateur interne : seule la spécialité (le reste appartient à Salesforce)
    @Transactional
    public TrainerDetailDto updateInternal(Long id, InternalTrainerUpdateRequest request) {
        Trainer trainer = findTrainer(id);
        checkIsInternal(trainer);

        // Photo avant, modification, photo après
        Map<String, String> before = snapshot(trainer);
        trainer.setSpecialty(request.specialty().trim());
        trainerRepository.save(trainer);
        Map<String, String> after = snapshot(trainer);

        auditService.logUpdate(AuditedEntity.TRAINER, trainer.getId(), before, after);

        return TrainerDetailDto.from(trainer, statusHistoryService.isTrainerActive(id));
    }

    // Active ou désactive un formateur : ajoute une ligne dans l'historique des statuts
    @Transactional
    public TrainerDetailDto setActive(Long id, boolean active) {
        Trainer trainer = findTrainer(id);

        // Règle : pas de changement vers le statut actuel
        if (statusHistoryService.isTrainerActive(id) == active) {
            throw new BusinessException(active ? "The trainer is already active" : "The trainer is already inactive");
        }

        if (active) {
            // Réactivation : son entreprise doit être active (formateur externe)
            checkCompanyIsActive(trainer);
            statusHistoryService.changeTrainerStatus(id, "ACTIVE");
        } else {
            // Désactivation : blocage si une session a lieu bientôt, sinon retraits puis INACTIVE
            LocalDate today = LocalDate.now();   // même date que SessionStatusScheduler
            if (leadsSessionSoon(id, today)) {
                throw new BusinessException("This trainer cannot be deactivated: they lead a session today or within "
                        + "the next " + noticeDays + " days. Replace them on this session first.");
            }
            deactivateAndUnassign(id, today);
        }
        return TrainerDetailDto.from(trainer, active);
    }

    // ---------- DÉSACTIVATION (formateur seul ou entreprise : CompanyService) ----------

    // Délai de prévenance (pour les messages d'erreur)
    public int getNoticeDays() {
        return noticeDays;
    }

    // Sessions d'un formateur dont le statut actuel est PLANNED ou IN_PROGRESS
    // (COMPLETED et CANCELLED ne changent jamais : elles gardent leurs formateurs)
    public List<SessionListView> plannedOrInProgressSessions(Long trainerId) {
        List<SessionListView> result = new ArrayList<>();
        List<Long> sessionIds = trainingSessionRepository.findIdsByTrainerId(trainerId);
        for (SessionListView session : sessionListViewRepository.findByIdInOrderByStartDateDesc(sessionIds)) {
            String status = session.getStatusCode();
            if (status.equals("PLANNED") || status.equals("IN_PROGRESS")) {
                result.add(session);
            }
        }
        return result;
    }

    // Règle : une session bloque la désactivation si elle a lieu entre aujourd'hui et aujourd'hui + N jours
    // (début ≤ aujourd'hui + N ET fin ≥ aujourd'hui) ; une session en cours bloque donc toujours
    public boolean isBlocking(SessionListView session, LocalDate today) {
        String status = session.getStatusCode();
        boolean activeStatus = status.equals("PLANNED") || status.equals("IN_PROGRESS");
        return activeStatus
                && !session.getStartDate().isAfter(today.plusDays(noticeDays))
                && !session.getEndDate().isBefore(today);
    }

    // Le formateur anime-t-il une session bloquante ?
    public boolean leadsSessionSoon(Long trainerId, LocalDate today) {
        for (SessionListView session : plannedOrInProgressSessions(trainerId)) {
            if (isBlocking(session, today)) {
                return true;
            }
        }
        return false;
    }

    // Retrait des sessions planifiées à venir (après aujourd'hui + N jours) et de toutes ses formations,
    // puis passage en INACTIVE. Chaque étape a son historique. Le blocage doit être vérifié AVANT.
    @Transactional
    public void deactivateAndUnassign(Long trainerId, LocalDate today) {
        deactivateAndUnassign(trainerId, today, null);
    }

    // Même chose, avec un commentaire sur la ligne de statut INACTIVE (synchronisation Salesforce)
    @Transactional
    public void deactivateAndUnassign(Long trainerId, LocalDate today, String comment) {
        // a. Sessions planifiées qui commencent après le délai
        for (SessionListView session : plannedOrInProgressSessions(trainerId)) {
            if (session.getStatusCode().equals("PLANNED")
                    && session.getStartDate().isAfter(today.plusDays(noticeDays))) {
                trainingSessionService.removeTrainer(session.getId(), trainerId);
            }
        }

        // b. Toutes ses formations (même logique que le retrait manuel)
        for (Long trainingId : trainingRepository.findIdsByTrainerId(trainerId)) {
            trainingService.unassignTrainer(trainingId, trainerId);
        }

        // c. Statut du formateur (admin connecté enregistré par StatusHistoryService)
        if (comment == null) {
            statusHistoryService.changeTrainerStatus(trainerId, "INACTIVE");
        } else {
            statusHistoryService.changeTrainerStatus(trainerId, "INACTIVE", comment);
        }
    }

    // ---------- SYNCHRONISATION AVEC SALESFORCE (appelée par TrainerSyncService) ----------
    // Chaque méthode a SA PROPRE transaction (REQUIRES_NEW) : une erreur sur un formateur n'annule pas les autres.

    // Met à jour un formateur interne avec son User Salesforce : prénom, nom, email, téléphone et pays,
    // s'ils ont changé. La spécialité n'est jamais modifiée (elle appartient au LMS).
    // Renvoie true si quelque chose a changé (historique du contenu : logUpdate).
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean updateFromSalesforce(Long trainerId, SalesforceEmployee employee) {
        Trainer trainer = findTrainer(trainerId);

        // Règles : un email dans Salesforce, et pas déjà utilisé par un AUTRE formateur (sinon : rien n'est modifié)
        checkHasEmail(employee);
        String email = employee.email().trim().toLowerCase();
        checkEmailIsFree(email, trainerId);

        Map<String, String> before = snapshot(trainer);
        if (employee.firstName() != null && !employee.firstName().isBlank()) {
            trainer.setFirstName(employee.firstName().trim());
        }
        if (employee.lastName() != null && !employee.lastName().isBlank()) {
            trainer.setLastName(employee.lastName().trim());
        }
        trainer.setEmail(email);
        trainer.setPhone(truncate(employee.phone(), 30));
        // Pays inconnu (ou absent) dans le LMS : le pays actuel est gardé
        Optional<Country> country = findCountryByName(employee.country());
        if (country.isPresent()) {
            trainer.setCountryId(country.get().getId());
        }
        Map<String, String> after = snapshot(trainer);

        if (before.equals(after)) {
            return false;   // rien n'a changé : pas d'enregistrement, pas d'historique
        }
        trainerRepository.save(trainer);
        auditService.logUpdate(AuditedEntity.TRAINER, trainerId, before, after);
        return true;
    }

    // Désactive un formateur interne qui n'est plus actif dans Salesforce : même règle que la désactivation
    // manuelle (refus s'il anime une session dans les N jours ; sinon retrait de ses formations et sessions planifiées).
    // Le commentaire est écrit sur la ligne de statut INACTIVE.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deactivateFromSalesforce(Long trainerId, LocalDate today, String comment) {
        if (leadsSessionSoon(trainerId, today)) {
            throw new BusinessException("No longer active in Salesforce, but leads a session today or within the next "
                    + noticeDays + " days: replace them on this session, then deactivate them");
        }
        deactivateAndUnassign(trainerId, today, comment);
    }

    // Règle : un formateur externe ne peut être réactivé que si son entreprise est active
    private void checkCompanyIsActive(Trainer trainer) {
        if (trainer.getCompanyId() == null) {
            return;   // formateur interne : pas d'entreprise partenaire
        }
        if (!statusHistoryService.isCompanyActive(trainer.getCompanyId())) {
            String name = companyRepository.findById(trainer.getCompanyId())
                    .map(Company::getName).orElse("of this trainer");
            throw new BusinessException("The company " + name + " is inactive: reactivate it first.");
        }
    }

    // ---------- MÉTHODES UTILITAIRES ----------

    // Trouve un formateur ou lance une erreur 404
    private Trainer findTrainer(Long id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer", id));
    }

    // Id du type EXTERNAL, lu dans la base (jamais écrit en dur)
    private Short externalTypeId() {
        return referenceDataService.getId("trainerTypes", "EXTERNAL");
    }

    // Id du type INTERNAL, lu dans la base (jamais écrit en dur)
    private Short internalTypeId() {
        return referenceDataService.getId("trainerTypes", "INTERNAL");
    }

    // Règle : seul un formateur interne passe par la modification des internes
    private void checkIsInternal(Trainer trainer) {
        if (!trainer.getTrainerTypeId().equals(internalTypeId())) {
            throw new BusinessException("Only an internal trainer can be updated here");
        }
    }

    // Règle : un employé ne peut être importé qu'une seule fois (même si le formateur est inactif)
    private void checkNotAlreadyTrainer(SalesforceEmployee employee) {
        if (trainerRepository.existsBySalesforceEmployeeId(employee.salesforceId())) {
            throw new BusinessException("This employee is already registered as a trainer");
        }
    }

    // Règle : l'employé doit avoir un email dans Salesforce
    private void checkHasEmail(SalesforceEmployee employee) {
        if (employee.email() == null || employee.email().isBlank()) {
            throw new BusinessException("This employee has no email in Salesforce");
        }
    }

    // Règle : le pays de l'employé (nom venant de Salesforce) doit exister dans le LMS
    private Country findEmployeeCountry(SalesforceEmployee employee) {
        String name = employee.country();
        if (name == null || name.isBlank()) {
            throw new BusinessException("This employee has no country in Salesforce");
        }
        return countryRepository.findByNameIgnoreCase(name.trim())
                .orElseThrow(() -> new BusinessException(
                        "The country \"" + name.trim() + "\" of this employee does not exist in the LMS"));
    }

    // Pays du LMS qui porte ce nom (vide si le nom est absent ou inconnu) : utilisé par la synchronisation
    private Optional<Country> findCountryByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return countryRepository.findByNameIgnoreCase(name.trim());
    }

    // Coupe un texte trop long (ex : téléphone Salesforce plus long que la colonne)
    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength).trim() : trimmed;
    }

    // Recopie les champs du formulaire dans le formateur
    private void copyFields(Trainer trainer, ExternalTrainerRequest request) {
        trainer.setFirstName(request.firstName().trim());
        trainer.setLastName(request.lastName().trim());
        trainer.setEmail(request.email().trim().toLowerCase());
        trainer.setPhone(request.phone());
        trainer.setCountryId(request.countryId());
        trainer.setCompanyId(request.companyId());
        trainer.setSpecialty(request.specialty().trim());
    }

    // Règle : l'email ne doit pas être utilisé par un autre formateur (majuscules ignorées)
    private void checkEmailIsFree(String email, Long currentTrainerId) {
        boolean used;
        if (currentTrainerId == null) {
            used = trainerRepository.existsByEmailIgnoreCase(email.trim());
        } else {
            used = trainerRepository.existsByEmailIgnoreCaseAndIdNot(email.trim(), currentTrainerId);
        }
        if (used) {
            throw new BusinessException("This email is already used by another trainer");
        }
    }

    // Règle : le pays doit exister
    private void checkCountry(Long countryId) {
        if (!countryRepository.existsById(countryId)) {
            throw new BusinessException("The selected country does not exist");
        }
    }

    // Règle : l'entreprise doit exister et être active
    // (sauf si c'est déjà l'entreprise actuelle du formateur)
    private void checkCompany(Long companyId, Long currentCompanyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BusinessException("The selected company does not exist"));

        boolean isNewCompany = !companyId.equals(currentCompanyId);
        if (isNewCompany && !statusHistoryService.isCompanyActive(companyId)) {
            throw new BusinessException("The company " + company.getName()
                    + " is inactive: a trainer cannot be linked to it");
        }
    }

    // "Photo" du formateur pour l'historique : nom du champ → valeur en texte
    private Map<String, String> snapshot(Trainer trainer) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("firstName", trainer.getFirstName());
        values.put("lastName", trainer.getLastName());
        values.put("email", trainer.getEmail());
        values.put("phone", trainer.getPhone());
        values.put("countryId", AuditService.str(trainer.getCountryId()));
        values.put("companyId", AuditService.str(trainer.getCompanyId()));
        values.put("specialty", trainer.getSpecialty());
        values.put("salesforceEmployeeId", trainer.getSalesforceEmployeeId());
        return values;
    }
}