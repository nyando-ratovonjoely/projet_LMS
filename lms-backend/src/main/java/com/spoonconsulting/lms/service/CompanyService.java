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
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyListViewRepository companyListViewRepository;
    private final CompanyRepository companyRepository;
    private final CountryRepository countryRepository;
    private final AuditService auditService;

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
                .orElseThrow(() -> new ResourceNotFoundException("Entreprise", id));
        return CompanyDetailDto.from(company);
    }

    // Création d'une entreprise, avec historique
    @Transactional
    public CompanyDetailDto create(CompanyRequest request) {
        // 1. Règles métier
        checkCountryAndTaxIds(request);

        // 2. Remplir la nouvelle entreprise
        Company company = new Company();
        copyFields(company, request);
        updateTaxIds(company, request.taxIds());

        // 3. Enregistrer (les identifiants fiscaux sont enregistrés avec, grâce à la cascade)
        Company saved = companyRepository.save(company);

        // 4. Historique : toutes les valeurs de départ
        auditService.logCreate(AuditedEntity.COMPANY, saved.getId(), snapshot(saved));

        return CompanyDetailDto.from(saved);
    }

    // Modification d'une entreprise, avec historique des champs modifiés
    @Transactional
    public CompanyDetailDto update(Long id, CompanyRequest request) {
        // 1. Trouver l'entreprise
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entreprise", id));

        // 2. Règles métier
        checkCountryAndTaxIds(request);

        // 3. Photo avant
        Map<String, String> before = snapshot(company);

        // 4. Appliquer les modifications
        copyFields(company, request);
        updateTaxIds(company, request.taxIds());
        companyRepository.save(company);

        // 5. Photo après + historique (seulement les champs modifiés)
        Map<String, String> after = snapshot(company);
        auditService.logUpdate(AuditedEntity.COMPANY, company.getId(), before, after);

        return CompanyDetailDto.from(company);
    }

    // Active ou désactive une entreprise, avec historique
    @Transactional
    public CompanyDetailDto setActive(Long id, boolean active) {
        Company company = companyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entreprise", id));

        Map<String, String> before = snapshot(company);
        company.setActive(active);
        companyRepository.save(company);
        Map<String, String> after = snapshot(company);

        auditService.logUpdate(AuditedEntity.COMPANY, company.getId(), before, after);

        return CompanyDetailDto.from(company);
    }

    // Recopie les champs simples du formulaire dans l'entreprise
    private void copyFields(Company company, CompanyRequest request) {
        company.setName(request.name().trim());
        company.setEmail(request.email().trim());
        company.setPhone(request.phone());
        company.setAddress(request.address());
        company.setCountryId(request.countryId());
        company.setBrief(request.brief());
    }

    // Règles métier : le pays existe, et chaque identifiant fiscal appartient à ce pays
    private void checkCountryAndTaxIds(CompanyRequest request) {
        Country country = countryRepository.findById(request.countryId())
                .orElseThrow(() -> new BusinessException("Le pays choisi n'existe pas"));

        if (request.taxIds() == null) {
            return;
        }
        for (CompanyTaxIdDto taxId : request.taxIds()) {
            boolean belongsToCountry = false;
            for (TaxIdType type : country.getTaxIdTypes()) {
                if (type.getId().equals(taxId.taxIdTypeId())) {
                    belongsToCountry = true;
                }
            }
            if (!belongsToCountry) {
                throw new BusinessException("L'identifiant fiscal " + taxId.taxIdTypeId()
                        + " ne correspond pas au pays " + country.getName());
            }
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
        values.put("active", AuditService.str(company.getActive()));
        for (CompanyTaxId taxId : company.getTaxIds()) {
            values.put("taxId_" + taxId.getTaxIdTypeId(), taxId.getValue());
        }
        return values;
    }
        
    // Met à jour les identifiants fiscaux : modifie, ajoute ou supprime (sans tout recréer)
    private void updateTaxIds(Company company, List<CompanyTaxIdDto> requested) {
        if (requested == null) {
            requested = new ArrayList<>();
        }

        // 1. Supprimer ceux qui ne sont plus dans le formulaire
        List<CompanyTaxId> toRemove = new ArrayList<>();
        for (CompanyTaxId existing : company.getTaxIds()) {
            if (findRequested(requested, existing.getTaxIdTypeId()) == null) {
                toRemove.add(existing);
            }
        }
        company.getTaxIds().removeAll(toRemove);

        // 2. Modifier ceux qui existent déjà, ajouter les nouveaux
        for (CompanyTaxIdDto dto : requested) {
            CompanyTaxId existing = findExisting(company, dto.taxIdTypeId());
            if (existing != null) {
                existing.setValue(dto.value().trim());
            } else {
                CompanyTaxId taxId = new CompanyTaxId();
                taxId.setCompany(company);
                taxId.setTaxIdTypeId(dto.taxIdTypeId());
                taxId.setValue(dto.value().trim());
                company.getTaxIds().add(taxId);
            }
        }
    }

    // Cherche un identifiant dans le formulaire, par type (null si absent)
    private CompanyTaxIdDto findRequested(List<CompanyTaxIdDto> requested, Long taxIdTypeId) {
        for (CompanyTaxIdDto dto : requested) {
            if (dto.taxIdTypeId().equals(taxIdTypeId)) {
                return dto;
            }
        }
        return null;
    }

    // Cherche un identifiant existant de l'entreprise, par type (null si absent)
    private CompanyTaxId findExisting(Company company, Long taxIdTypeId) {
        for (CompanyTaxId taxId : company.getTaxIds()) {
            if (taxId.getTaxIdTypeId().equals(taxIdTypeId)) {
                return taxId;
            }
        }
        return null;
    }
}