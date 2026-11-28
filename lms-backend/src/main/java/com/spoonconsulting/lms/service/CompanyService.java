package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto;
import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto.SessionImpact;
import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto.TrainerImpact;
import com.spoonconsulting.lms.dto.company.CompanyDetailDto;
import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.dto.company.CompanyRequest;
import com.spoonconsulting.lms.dto.company.CompanyTaxIdDto;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.view.CompanyListView;
import com.spoonconsulting.lms.entity.CompanyTaxId;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.TaxIdType;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.CompanyListViewRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyListViewRepository companyListViewRepository;
    private final CompanyRepository companyRepository;
    private final CountryRepository countryRepository;
    private final AuditService auditService;
    private final StatusHistoryService statusHistoryService;

    // Pour la désactivation en cascade des formateurs de l'entreprise
    private final TrainerRepository trainerRepository;
    private final TrainingRepository trainingRepository;
    private final TrainingSessionRepository trainingSessionRepository;
    private final TrainingListViewRepository trainingListViewRepository;
    private final SessionListViewRepository sessionListViewRepository;
    private final TrainingService trainingService;
    private final TrainingSessionService trainingSessionService;

    // Délai de prévenance : nombre de jours après aujourd'hui pendant lesquels une session bloque
    // la désactivation (application.yaml : lms.companies.deactivation-notice-days)
    @Value("${lms.companies.deactivation-notice-days}")
    private int noticeDays;

    // Liste de toutes les entreprises (via la vue v_company_list)
    @Transactional(readOnly = true)
    public List<CompanyListDto> getAll() {
        List<CompanyListDto> result = new ArrayList<>();
        for (CompanyListView view : companyListViewRepository.findAllByOrderByNameAsc()) {
            result.add(CompanyListDto.from(view));
        }
        return result;
    }

    // Détail d'une entreprise (erreur 404 si elle n'existe pas)
    @Transactional(readOnly = true)
    public CompanyDetailDto getById(Long id) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));
        return CompanyDetailDto.from(company, statusHistoryService.isCompanyActive(id));
    }

    // Création d'une entreprise, avec historique
    @Transactional
    public CompanyDetailDto create(CompanyRequest request) {
        // 1. Règles métier
        checkEmailIsFree(request.email(), null);
        Country country = checkCountryAndTaxIds(request);
        checkTaxIdsAreFree(request, country, null);

        // 2. Remplir la nouvelle entreprise
        Company company = new Company();
        copyFields(company, request);
        replaceTaxIds(company, request.taxIds());

        // 3. Enregistrer (les identifiants fiscaux sont enregistrés avec, grâce à la cascade)
        Company saved = companyRepository.save(company);

        // 4. Historique : toutes les valeurs de départ
        auditService.logCreate(AuditedEntity.COMPANY, saved.getId(), snapshot(saved));

        // Statut de départ : ACTIVE (première ligne de l'historique des statuts)
        statusHistoryService.changeCompanyStatus(saved.getId(), "ACTIVE");

        return CompanyDetailDto.from(saved, true);
    }

    // Modification d'une entreprise, avec historique des champs modifiés
    @Transactional
    public CompanyDetailDto update(Long id, CompanyRequest request) {
        // 1. Trouver l'entreprise
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));

        // 2. Règles métier
        checkEmailIsFree(request.email(), id);
        Country country = checkCountryAndTaxIds(request);
        checkTaxIdsAreFree(request, country, id);   // l'entreprise elle-même n'est pas comptée

        // 3. Photo avant
        Map<String, String> before = snapshot(company);

        // 4. Appliquer les modifications
        copyFields(company, request);
        replaceTaxIds(company, request.taxIds());
        companyRepository.save(company);

        // 5. Photo après + historique (seulement les champs modifiés)
        Map<String, String> after = snapshot(company);
        auditService.logUpdate(AuditedEntity.COMPANY, company.getId(), before, after);

        return CompanyDetailDto.from(company, statusHistoryService.isCompanyActive(id));
    }

    // Active ou désactive une entreprise : ajoute une ligne dans l'historique des statuts
    @Transactional
    public CompanyDetailDto setActive(Long id, boolean active) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));

        // Règle : pas de changement vers le statut actuel
        if (statusHistoryService.isCompanyActive(id) == active) {
            throw new BusinessException(active ? "The company is already active" : "The company is already inactive");
        }

        // Désactivation : d'abord les formateurs actifs (blocage puis cascade), dans la même transaction.
        // La réactivation ne réactive PAS les formateurs.
        if (!active) {
            List<Trainer> trainers = activeTrainers(id);
            LocalDate today = LocalDate.now();   // même date que SessionStatusScheduler
            checkNoTrainerLeadsSoon(trainers, today);
            deactivateTrainers(trainers, today);
        }

        statusHistoryService.changeCompanyStatus(id, active ? "ACTIVE" : "INACTIVE");
        return CompanyDetailDto.from(company, active);
    }

    // Ce que la désactivation va changer (fenêtre d'alerte du frontend) : formateurs actifs,
    // leurs formations, leurs sessions planifiées ou en cours, et les sessions qui bloquent
    @Transactional(readOnly = true)
    public CompanyDeactivationImpactDto getDeactivationImpact(Long id) {
        companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Company", id));

        LocalDate today = LocalDate.now();
        boolean blocked = false;
        List<TrainerImpact> trainers = new ArrayList<>();

        for (Trainer trainer : activeTrainers(id)) {
            // Titres des formations affectées
            List<String> trainingTitles = new ArrayList<>();
            List<Long> trainingIds = trainingRepository.findIdsByTrainerId(trainer.getId());
            for (TrainingListView training : trainingListViewRepository.findByIdInOrderByTitleAsc(trainingIds)) {
                trainingTitles.add(training.getTitle());
            }

            // Sessions planifiées ou en cours, avec celles qui bloquent
            List<SessionImpact> sessions = new ArrayList<>();
            for (SessionListView session : plannedOrInProgressSessions(trainer.getId())) {
                boolean blocking = isBlocking(session, today);
                if (blocking) {
                    blocked = true;
                }
                sessions.add(new SessionImpact(session.getId(), session.getTrainingTitle(),
                        session.getStartDate(), session.getEndDate(), session.getStatusCode(), blocking));
            }

            String fullName = trainer.getFirstName() + " " + trainer.getLastName();
            trainers.add(new TrainerImpact(trainer.getId(), fullName, trainingTitles, sessions));
        }
        return new CompanyDeactivationImpactDto(blocked, trainers);
    }

    // ---------- DÉSACTIVATION EN CASCADE ----------

    // Les formateurs ACTIFS de l'entreprise (les inactifs ne sont jamais touchés)
    private List<Trainer> activeTrainers(Long companyId) {
        List<Trainer> result = new ArrayList<>();
        for (Trainer trainer : trainerRepository.findByCompanyId(companyId)) {
            if (statusHistoryService.isTrainerActive(trainer.getId())) {
                result.add(trainer);
            }
        }
        return result;
    }

    // Sessions d'un formateur dont le statut actuel est PLANNED ou IN_PROGRESS
    // (COMPLETED et CANCELLED ne changent jamais : elles gardent leurs formateurs)
    private List<SessionListView> plannedOrInProgressSessions(Long trainerId) {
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

    // Règle : une session bloque si elle a lieu entre aujourd'hui et aujourd'hui + N jours
    // (début ≤ aujourd'hui + N ET fin ≥ aujourd'hui) ; une session en cours bloque donc toujours
    private boolean isBlocking(SessionListView session, LocalDate today) {
        String status = session.getStatusCode();
        boolean activeStatus = status.equals("PLANNED") || status.equals("IN_PROGRESS");
        return activeStatus
                && !session.getStartDate().isAfter(today.plusDays(noticeDays))
                && !session.getEndDate().isBefore(today);
    }

    // Règle : refus si un formateur actif anime une session bloquante (revérifié à chaque désactivation)
    private void checkNoTrainerLeadsSoon(List<Trainer> trainers, LocalDate today) {
        for (Trainer trainer : trainers) {
            for (SessionListView session : plannedOrInProgressSessions(trainer.getId())) {
                if (isBlocking(session, today)) {
                    throw new BusinessException("This company cannot be deactivated: some of its trainers lead "
                            + "a session today or within the next " + noticeDays + " days. "
                            + "Replace them on these sessions first.");
                }
            }
        }
    }

    // Cascade, pour chaque formateur actif : retrait des sessions planifiées à venir,
    // retrait de toutes ses formations, puis passage en INACTIVE (chaque étape a son historique)
    private void deactivateTrainers(List<Trainer> trainers, LocalDate today) {
        for (Trainer trainer : trainers) {
            Long trainerId = trainer.getId();

            // a. Sessions planifiées qui commencent après aujourd'hui + N jours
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
            statusHistoryService.changeTrainerStatus(trainerId, "INACTIVE");
        }
    }

    // Recopie les champs simples du formulaire dans l'entreprise
    private void copyFields(Company company, CompanyRequest request) {
        company.setName(request.name().trim());
        company.setEmail(request.email().trim().toLowerCase());
        company.setPhone(request.phone());
        company.setAddress(request.address());
        company.setCountryId(request.countryId());
        company.setBrief(request.brief());
    }

    // Règles métier : le pays existe, et chaque identifiant fiscal appartient à ce pays (renvoie le pays)
    private Country checkCountryAndTaxIds(CompanyRequest request) {
        Country country = countryRepository.findById(request.countryId())
                .orElseThrow(() -> new BusinessException("The selected country does not exist"));

        if (request.taxIds() == null) {
            return country;
        }
        Set<Long> seen = new HashSet<>();
        for (CompanyTaxIdDto taxId : request.taxIds()) {
            // Règle : un seul identifiant fiscal par type
            if (!seen.add(taxId.taxIdTypeId())) {
                throw new BusinessException("The same tax identifier type cannot be added twice");
            }
            boolean belongsToCountry = false;
            for (TaxIdType type : country.getTaxIdTypes()) {
                if (type.getId().equals(taxId.taxIdTypeId())) {
                    belongsToCountry = true;
                }
            }
            if (!belongsToCountry) {
                throw new BusinessException("The tax identifier type " + taxId.taxIdTypeId()
                        + " does not belong to the country " + country.getName());
            }
        }
        return country;
    }

    // Règle : un identifiant fiscal (même type, même valeur) n'appartient qu'à une seule entreprise.
    // Valeur comparée sans espaces et sans majuscules ; currentCompanyId = null en création.
    // L'erreur est rangée sous le champ du formulaire (taxId_<id du type>).
    private void checkTaxIdsAreFree(CompanyRequest request, Country country, Long currentCompanyId) {
        if (request.taxIds() == null) {
            return;
        }
        for (CompanyTaxIdDto taxId : request.taxIds()) {
            String normalizedValue = taxId.value().replace(" ", "").toUpperCase();
            if (companyRepository.existsTaxIdUsedByAnotherCompany(taxId.taxIdTypeId(), normalizedValue, currentCompanyId)) {
                throw new BusinessException("taxId_" + taxId.taxIdTypeId(),
                        "This " + taxIdTypeCode(country, taxId.taxIdTypeId()) + " is already used by another company.");
            }
        }
    }

    // Code d'un type d'identifiant fiscal du pays (ex : NIF), pour le message d'erreur
    private String taxIdTypeCode(Country country, Long taxIdTypeId) {
        for (TaxIdType type : country.getTaxIdTypes()) {
            if (type.getId().equals(taxIdTypeId)) {
                return type.getCode();
            }
        }
        return "tax identifier";
    }

    // Règle : l'email ne doit pas être utilisé par une autre entreprise (majuscules ignorées)
    private void checkEmailIsFree(String email, Long currentCompanyId) {
        boolean used;
        if (currentCompanyId == null) {
            used = companyRepository.existsByEmailIgnoreCase(email.trim());
        } else {
            used = companyRepository.existsByEmailIgnoreCaseAndIdNot(email.trim(), currentCompanyId);
        }
        if (used) {
            throw new BusinessException("This email is already used by another company");
        }
    }

    // "Photo" de l'entreprise pour l'historique : nom du champ → valeur en texte
    private Map<String, String> snapshot(Company company) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("name", company.getName());
        values.put("email", company.getEmail());
        values.put("phone", company.getPhone());
        values.put("address", company.getAddress());
        values.put("countryId", AuditService.str(company.getCountryId()));
        values.put("brief", company.getBrief());
        for (CompanyTaxId taxId : company.getTaxIds()) {
            values.put("taxId_" + taxId.getTaxIdTypeId(), taxId.getValue());
        }
        return values;
    }

    // Remplace les identifiants fiscaux de l'entreprise par ceux du formulaire
    private void replaceTaxIds(Company company, List<CompanyTaxIdDto> requested) {
        // 1. Supprimer les anciens, et exécuter la suppression tout de suite en base
        company.getTaxIds().clear();
        companyRepository.flush();

        // 2. Ajouter ceux du formulaire
        if (requested != null) {
            for (CompanyTaxIdDto dto : requested) {
                CompanyTaxId taxId = new CompanyTaxId();
                taxId.setCompany(company);
                taxId.setTaxIdTypeId(dto.taxIdTypeId());
                taxId.setValue(dto.value().trim());
                company.getTaxIds().add(taxId);
            }
        }
    }
}