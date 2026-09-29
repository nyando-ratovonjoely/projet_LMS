package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.reference.CompetenceDto;
import com.spoonconsulting.lms.dto.reference.CountryDto;
import com.spoonconsulting.lms.dto.reference.ReferenceDto;
import com.spoonconsulting.lms.entity.Competence;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.view.ReferenceDataView;
import com.spoonconsulting.lms.repository.CompetenceRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.ReferenceDataViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReferenceDataService {

    private final ReferenceDataViewRepository referenceDataViewRepository;
    private final CountryRepository countryRepository;
    private final CompetenceRepository competenceRepository;

    // Renvoie toutes les listes : { "trainingCategories": [...], "deliveryModes": [...], ... }
    public Map<String, List<ReferenceDto>> getAllReferences() {
        Map<String, List<ReferenceDto>> result = new LinkedHashMap<>();

        for (ReferenceDataView row : referenceDataViewRepository.findAllByOrderByRefTypeAscRefIdAsc()) {
            // Si la liste n'existe pas encore dans le résultat, on la crée
            List<ReferenceDto> list = result.get(row.getRefType());
            if (list == null) {
                list = new ArrayList<>();
                result.put(row.getRefType(), list);
            }
            list.add(new ReferenceDto(row.getRefId(), row.getCode(), row.getLabel()));
        }
        return result;
    }

    // Renvoie les pays triés par nom, avec leurs identifiants fiscaux
    public List<CountryDto> getCountries() {
        List<CountryDto> result = new ArrayList<>();
        for (Country country : countryRepository.findAll(Sort.by("name"))) {
            result.add(CountryDto.from(country));
        }
        return result;
    }

    // Toutes les compétences, triées par nom
    public List<CompetenceDto> getCompetences() {
        List<CompetenceDto> result = new ArrayList<>();
        for (Competence competence : competenceRepository.findAll(Sort.by("name"))) {
            result.add(CompetenceDto.from(competence));
        }
        return result;
    }

    // Id d'une valeur de référence à partir de son code, ex : getId("trainingStatuses", "DRAFT")
    public Short getId(String refType, String code) {
        return referenceDataViewRepository.findByRefTypeAndCode(refType, code)
                .orElseThrow(() -> new IllegalStateException("Référence manquante : " + refType + " " + code))
                .getRefId();
    }
}