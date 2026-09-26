package com.spoonconsulting.lms.dto.reference;

import java.util.List;

public record ReferenceDataResponse(
        List<ReferenceDto> trainerTypes,
        List<ReferenceDto> trainingCategories,
        List<ReferenceDto> deliveryModes,
        List<ReferenceDto> trainingLevels,
        List<ReferenceDto> trainingStatuses,
        List<ReferenceDto> targetRoles,
        List<ReferenceDto> competencyLevels,
        List<ReferenceDto> lessonTypes,
        List<ReferenceDto> attachmentTypes,
        List<ReferenceDto> sessionStatuses,
        List<ReferenceDto> quizStatuses,
        List<ReferenceDto> actionTypes
) {
}