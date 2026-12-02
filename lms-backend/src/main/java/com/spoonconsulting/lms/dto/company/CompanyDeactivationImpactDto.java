package com.spoonconsulting.lms.dto.company;

import java.time.LocalDate;
import java.util.List;

// Conséquences de la désactivation d'une entreprise, affichées dans la fenêtre d'alerte :
// blocked = vrai si au moins un formateur anime une session aujourd'hui ou dans les 2 jours
public record CompanyDeactivationImpactDto(
        boolean blocked,
        List<TrainerImpact> trainers
) {

    // Un formateur actif de l'entreprise, avec ses formations et ses sessions planifiées ou en cours
    public record TrainerImpact(
            Long id,
            String fullName,
            List<String> trainingTitles,
            List<SessionImpact> sessions
    ) {
    }

    // Une session du formateur ; blocking = vrai si elle empêche la désactivation
    public record SessionImpact(
            Long sessionId,
            String trainingTitle,
            LocalDate startDate,
            LocalDate endDate,
            String statusCode,
            boolean blocking
    ) {
    }
}
