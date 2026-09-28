package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.ExternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.TrainerDetailDto;
import com.spoonconsulting.lms.dto.trainer.TrainerListDto;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.ReferenceDataViewRepository;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TrainerService {

    private final TrainerListViewRepository trainerListViewRepository;
    private final TrainerRepository trainerRepository;
    private final CountryRepository countryRepository;
    private final CompanyRepository companyRepository;
    private final ReferenceDataViewRepository referenceDataViewRepository;
    private final AuditService auditService;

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
        return TrainerDetailDto.from(findTrainer(id));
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

        return TrainerDetailDto.from(saved);
    }

    // Modification d'un formateur externe, avec historique des champs modifiés
    @Transactional
    public TrainerDetailDto updateExternal(Long id, ExternalTrainerRequest request) {
        // 1. Trouver le formateur, et vérifier que c'est bien un externe
        Trainer trainer = findTrainer(id);
        if (!trainer.getTrainerTypeId().equals(externalTypeId())) {
            throw new BusinessException("Ce formateur n'est pas un formateur externe");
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

        return TrainerDetailDto.from(trainer);
    }

    // Active ou désactive un formateur (interne ou externe), avec historique
    @Transactional
    public TrainerDetailDto setActive(Long id, boolean active) {
        Trainer trainer = findTrainer(id);

        Map<String, String> before = snapshot(trainer);
        trainer.setActive(active);
        trainerRepository.save(trainer);
        Map<String, String> after = snapshot(trainer);

        auditService.logUpdate(AuditedEntity.TRAINER, trainer.getId(), before, after);

        return TrainerDetailDto.from(trainer);
    }

    // ---------- MÉTHODES UTILITAIRES ----------

    // Trouve un formateur ou lance une erreur 404
    private Trainer findTrainer(Long id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formateur", id));
    }

    // Id du type EXTERNAL, lu dans la base (jamais écrit en dur)
    private Short externalTypeId() {
        return referenceDataViewRepository.findByRefTypeAndCode("trainerTypes", "EXTERNAL")
                .orElseThrow(() -> new IllegalStateException("Type de formateur EXTERNAL manquant"))
                .getRefId();
    }

    // Recopie les champs du formulaire dans le formateur
    private void copyFields(Trainer trainer, ExternalTrainerRequest request) {
        trainer.setFirstName(request.firstName().trim());
        trainer.setLastName(request.lastName().trim());
        trainer.setEmail(request.email().trim());
        trainer.setPhone(request.phone());
        trainer.setCountryId(request.countryId());
        trainer.setCompanyId(request.companyId());
        trainer.setSpecialty(request.specialty().trim());
    }

    // Règle : l'email ne doit pas être utilisé par un autre formateur
    private void checkEmailIsFree(String email, Long currentTrainerId) {
        boolean used;
        if (currentTrainerId == null) {
            used = trainerRepository.existsByEmail(email.trim());
        } else {
            used = trainerRepository.existsByEmailAndIdNot(email.trim(), currentTrainerId);
        }
        if (used) {
            throw new BusinessException("Cet email est déjà utilisé par un autre formateur");
        }
    }

    // Règle : le pays doit exister
    private void checkCountry(Long countryId) {
        if (!countryRepository.existsById(countryId)) {
            throw new BusinessException("Le pays choisi n'existe pas");
        }
    }

    // Règle : l'entreprise doit exister et être active
    // (sauf si c'est déjà l'entreprise actuelle du formateur)
    private void checkCompany(Long companyId, Long currentCompanyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BusinessException("L'entreprise choisie n'existe pas"));

        boolean isNewCompany = !companyId.equals(currentCompanyId);
        if (isNewCompany && !company.getActive()) {
            throw new BusinessException("L'entreprise " + company.getName()
                    + " est désactivée : impossible d'y rattacher un formateur");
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
        values.put("active", AuditService.str(trainer.getActive()));
        return values;
    }
}