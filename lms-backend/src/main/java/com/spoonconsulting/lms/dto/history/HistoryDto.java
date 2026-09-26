package com.spoonconsulting.lms.dto.history;

import com.spoonconsulting.lms.entity.view.AdminActionHistoryView;

import java.time.Instant;

// Une ligne d'historique = un champ modifié lors d'une action
public record HistoryDto(
        Long actionId,
        Instant actionDate,
        String actionCode,
        String actionLabel,
        String adminName,
        String fieldName,
        String oldValue,
        String newValue
) {
    public static HistoryDto from(AdminActionHistoryView row) {
        return new HistoryDto(row.getActionId(), row.getActionDate(),
                row.getActionCode(), row.getActionLabel(), row.getAdminName(),
                row.getFieldName(), row.getOldValue(), row.getNewValue());
    }
}