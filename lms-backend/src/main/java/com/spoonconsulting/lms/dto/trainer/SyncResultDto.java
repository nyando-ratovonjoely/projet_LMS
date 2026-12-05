package com.spoonconsulting.lms.dto.trainer;

import java.util.List;

// Résumé d'une synchronisation des formateurs internes avec Salesforce
public record SyncResultDto(
        int checked,              // formateurs internes actifs vérifiés
        int updated,              // mis à jour (prénom, nom, email, téléphone ou pays)
        int deactivated,          // désactivés (plus actifs dans Salesforce)
        int unchanged,            // rien n'a changé
        int skippedInactive,      // formateurs internes déjà inactifs : ignorés, jamais réactivés
        List<ToHandle> toHandle   // à traiter par l'admin : bloqués par une session proche, ou en erreur
) {

    // Un formateur à traiter, avec la raison
    public record ToHandle(Long trainerId, String name, String reason) {
    }
}
