package com.spoonconsulting.lms.dto.learningpath;

import com.spoonconsulting.lms.entity.view.LearningPathListView;

import java.math.BigDecimal;
import java.time.Instant;

// Un parcours dans la liste, tel que Vue le reçoit
public record LearningPathListDto(
        Long id,
        String name,
        String description,
        Short statusId,
        String statusCode,
        String statusLabel,
        Long sectionCount,
        Long trainingCount,
        BigDecimal totalDays,
        Instant createdAt,
        Instant updatedAt,
        String trainingIds
) {
    public static LearningPathListDto from(LearningPathListView view) {
        return new LearningPathListDto(view.getId(), view.getName(), view.getDescription(),
                view.getStatusId(), view.getStatusCode(), view.getStatusLabel(),
                view.getSectionCount(), view.getTrainingCount(), view.getTotalDays(),
                view.getCreatedAt(), view.getUpdatedAt(), view.getTrainingIds());
    }
}