package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.reference.*;
import com.spoonconsulting.lms.entity.reference.ReferenceEntity;
import com.spoonconsulting.lms.mapper.ReferenceMapper;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.TaxIdTypeRepository;
import com.spoonconsulting.lms.repository.reference.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReferenceDataService {

    private static final Sort BY_ID = Sort.by("id");

    private final TrainerTypeRepository trainerTypeRepository;
    private final TrainingCategoryRepository trainingCategoryRepository;
    private final DeliveryModeRepository deliveryModeRepository;
    private final TrainingLevelRepository trainingLevelRepository;
    private final TrainingStatusRepository trainingStatusRepository;
    private final TargetRoleRepository targetRoleRepository;
    private final CompetencyLevelRepository competencyLevelRepository;
    private final LessonTypeRepository lessonTypeRepository;
    private final AttachmentTypeRepository attachmentTypeRepository;
    private final SessionStatusRepository sessionStatusRepository;
    private final QuizStatusRepository quizStatusRepository;
    private final ActionTypeRepository actionTypeRepository;
    private final CountryRepository countryRepository;
    private final TaxIdTypeRepository taxIdTypeRepository;
    private final ReferenceMapper mapper;

    public ReferenceDataResponse getAllReferences() {
        return new ReferenceDataResponse(
                toDtos(trainerTypeRepository.findAll(BY_ID)),
                toDtos(trainingCategoryRepository.findAll(BY_ID)),
                toDtos(deliveryModeRepository.findAll(BY_ID)),
                toDtos(trainingLevelRepository.findAll(BY_ID)),
                toDtos(trainingStatusRepository.findAll(BY_ID)),
                toDtos(targetRoleRepository.findAll(BY_ID)),
                toDtos(competencyLevelRepository.findAll(BY_ID)),
                toDtos(lessonTypeRepository.findAll(BY_ID)),
                toDtos(attachmentTypeRepository.findAll(BY_ID)),
                toDtos(sessionStatusRepository.findAll(BY_ID)),
                toDtos(quizStatusRepository.findAll(BY_ID)),
                toDtos(actionTypeRepository.findAll(BY_ID))
        );
    }

    public List<CountryDto> getCountries() {
        Map<Long, List<TaxIdTypeDto>> taxIdTypesByCountry = taxIdTypeRepository.findAll(BY_ID)
                .stream()
                .collect(Collectors.groupingBy(
                        taxIdType -> taxIdType.getCountry().getId(),
                        Collectors.mapping(mapper::toTaxIdTypeDto, Collectors.toList())));

        return countryRepository.findAll(Sort.by("name"))
                .stream()
                .map(country -> mapper.toCountryDto(country,
                        taxIdTypesByCountry.getOrDefault(country.getId(), List.of())))
                .toList();
    }

    private List<ReferenceDto> toDtos(List<? extends ReferenceEntity> entities) {
        return entities.stream().map(mapper::toReferenceDto).toList();
    }
}