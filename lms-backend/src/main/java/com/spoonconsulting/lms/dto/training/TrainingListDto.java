package com.spoonconsulting.lms.dto.training;

import com.spoonconsulting.lms.entity.view.TrainingListView;

import java.math.BigDecimal;
import java.time.Instant;

// Une formation dans le catalogue, telle que Vue la reçoit
public record TrainingListDto(
        Long id,
        String title,
        String description,
        BigDecimal numberOfDays,
        Short categoryId,
        String categoryLabel,
        Short statusId,
        String statusCode,
        String statusLabel,
        String levelLabel,
        String deliveryModeLabel,
        String targetRoles,
        Long moduleCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static TrainingListDto from(TrainingListView view) {
        return new TrainingListDto(view.getId(), view.getTitle(), view.getDescription(),
                view.getNumberOfDays(), view.getCategoryId(), view.getCategoryLabel(),
                view.getStatusId(), view.getStatusCode(), view.getStatusLabel(),
                view.getLevelLabel(), view.getDeliveryModeLabel(), view.getTargetRoles(),
                view.getModuleCount(), view.getCreatedAt(), view.getUpdatedAt());
    }
}