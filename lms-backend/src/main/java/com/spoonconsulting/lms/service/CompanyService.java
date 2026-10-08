package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.company.CompanyDetailDto;
import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.dto.company.CompanyRequest;
import com.spoonconsulting.lms.dto.company.CompanyTaxIdDto;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.view.CompanyListView;
import com.spoonconsulting.lms.entity.CompanyTaxId;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.TaxIdType;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.CompanyListViewRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        checkCountryAndTaxIds(request);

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
        checkCountryAndTaxIds(request);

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

        statusHistoryService.changeCompanyStatus(id, active ? "ACTIVE" : "INACTIVE");
        return CompanyDetailDto.from(company, active);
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

    // Règles métier : le pays existe, et chaque identifiant fiscal appartient à ce pays
    private void checkCountryAndTaxIds(CompanyRequest request) {
        Country country = countryRepository.findById(request.countryId())
                .orElseThrow(() -> new BusinessException("The selected country does not exist"));

        if (request.taxIds() == null) {
            return;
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