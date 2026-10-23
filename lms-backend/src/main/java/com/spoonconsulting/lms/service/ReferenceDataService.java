package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.reference.CompetencyDto;
import com.spoonconsulting.lms.dto.reference.CountryDto;
import com.spoonconsulting.lms.dto.reference.ReferenceDto;
import com.spoonconsulting.lms.dto.reference.RoomDto;
import com.spoonconsulting.lms.entity.Competency;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.Room;
import com.spoonconsulting.lms.entity.view.ReferenceDataView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.CompetencyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.ReferenceDataViewRepository;
import com.spoonconsulting.lms.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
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
    private final CompetencyRepository competenceRepository;
    private final RoomRepository roomRepository;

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
        for (Country country : countryRepository.findAllByOrderByNameAsc()) {
            result.add(CountryDto.from(country));
        }
        return result;
    }

    // Toutes les compétences, triées par nom
    public List<CompetencyDto> getCompetencies() {
        List<CompetencyDto> result = new ArrayList<>();
        for (Competency competence : competenceRepository.findAllByOrderByNameAsc()) {
            result.add(CompetencyDto.from(competence));
        }
        return result;
    }

    // Id d'une valeur de référence à partir de son code, ex : getId("trainingStatuses", "DRAFT")
    public Short getId(String refType, String code) {
        return referenceDataViewRepository.findByRefTypeAndCode(refType, code)
                .orElseThrow(() -> new IllegalStateException("Référence manquante : " + refType + " " + code))
                .getRefId();
    }

    // Code d'une valeur de référence à partir de son id, ex : getCode("lessonTypes", 1) → "THEORY"
    public String getCode(String refType, Short id) {
        return referenceDataViewRepository.findByRefTypeAndRefId(refType, id)
                .orElseThrow(() -> new IllegalStateException("Référence manquante : " + refType + " " + id))
                .getCode();
    }

    // Libellé d'une valeur de référence à partir de son id, ex : getLabel("lessonTypes", 1) → "Theory"
    public String getLabel(String refType, Short id) {
        return referenceDataViewRepository.findByRefTypeAndRefId(refType, id)
                .orElseThrow(() -> new IllegalStateException("Référence manquante : " + refType + " " + id))
                .getLabel();
    }

    // Règle : un id de référence envoyé par le formulaire doit exister (sinon erreur 400)
    // ex : checkExists("deliveryModes", 99, "delivery mode") → "Invalid delivery mode (id 99)"
    public void checkExists(String refType, Short id, String fieldLabel) {
        if (referenceDataViewRepository.findByRefTypeAndRefId(refType, id).isEmpty()) {
            throw new BusinessException("Invalid " + fieldLabel + " (id " + id + ")");
        }
    }

    // Toutes les salles, triées par nom
    public List<RoomDto> getRooms() {
        List<RoomDto> result = new ArrayList<>();
        for (Room room : roomRepository.findAllByOrderByNameAsc()) {
            result.add(RoomDto.from(room));
        }
        return result;
    }
}