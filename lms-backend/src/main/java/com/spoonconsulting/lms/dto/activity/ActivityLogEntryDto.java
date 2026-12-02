package com.spoonconsulting.lms.dto.activity;

import java.time.Instant;

// Une ligne du journal d'activité, telle que Vue la reçoit
public record ActivityLogEntryDto(
        String id,
        Instant occurredAt,
        String author,          // nom de l'admin, "System" (passage automatique) ou "—"
        boolean system,         // true pour un passage automatique (affiché discrètement)
        String entityType,
        Long entityId,
        String entityName,      // null si l'élément n'existe plus
        Long linkId,
        String actionKind,
        String action,
        String detail
) {
}
