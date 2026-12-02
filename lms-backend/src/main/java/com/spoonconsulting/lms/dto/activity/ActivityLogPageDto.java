package com.spoonconsulting.lms.dto.activity;

import java.time.LocalDate;
import java.util.List;

// Une page du journal : les lignes, la page (à partir de 1), sa taille, le nombre total de lignes,
// et la période réellement utilisée (le frontend l'affiche : 7 derniers jours par défaut)
public record ActivityLogPageDto(
        List<ActivityLogEntryDto> items,
        int page,
        int size,
        long total,
        LocalDate from,
        LocalDate to
) {
}
