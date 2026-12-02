package com.spoonconsulting.lms.dto.history;

import java.time.Instant;
import java.util.List;

// Une ligne de l'historique simple (chronologie) : une action, avec un court détail
public record TimelineEntryDto(
        Instant date,
        String adminName,           // nom de l'admin, "System" ou "—"
        String action,              // "Created", "Updated", "Published", "Cancelled"...
        List<String> changedFields, // pour "Updated" : noms TECHNIQUES des champs modifiés (le frontend met les libellés)
        String fromStatus,          // libellé de l'ancien statut (changement de statut), sinon null
        String toStatus,            // libellé du nouveau statut, sinon null
        String reason               // motif d'annulation, sinon null
) {
}
