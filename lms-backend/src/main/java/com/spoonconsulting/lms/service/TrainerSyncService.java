package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.SyncResultDto;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.salesforce.SalesforceClient;
import com.spoonconsulting.lms.salesforce.SalesforceEmployee;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Synchronisation des formateurs internes avec Salesforce (bouton "Sync with Salesforce" et tâche de nuit).
// Pas de @Transactional ici : chaque formateur est traité dans SA transaction (méthodes de TrainerService),
// une erreur sur l'un n'annule donc pas les autres.
@Service
@RequiredArgsConstructor
public class TrainerSyncService {

    private static final Logger log = LoggerFactory.getLogger(TrainerSyncService.class);

    // Commentaire écrit sur la ligne de statut d'une désactivation (seulement là)
    public static final String AUTOMATIC_SYNC_COMMENT = "Automatic sync (Salesforce)";   // tâche de nuit
    public static final String MANUAL_SYNC_COMMENT = "Salesforce sync";                  // bouton

    private final SalesforceClient salesforceClient;
    private final TrainerRepository trainerRepository;
    private final StatusHistoryService statusHistoryService;
    private final TrainerService trainerService;

    // automatic = true pour la tâche de nuit (pas d'auteur), false pour le bouton (auteur = l'admin connecté)
    public SyncResultDto synchronize(boolean automatic) {
        return synchronize(automatic, LocalDate.now());   // même date que SessionStatusScheduler
    }

    // Avec la date du jour en paramètre (pour les tests)
    public SyncResultDto synchronize(boolean automatic, LocalDate today) {
        // 1. Les employés actifs, lus UNE seule fois. Salesforce indisponible : l'erreur remonte, rien n'est modifié.
        List<SalesforceEmployee> employees = salesforceClient.findActiveEmployees();
        checkNotEmpty(employees);
        Map<String, SalesforceEmployee> employeesById = new HashMap<>();
        for (SalesforceEmployee employee : employees) {
            employeesById.put(employee.salesforceId(), employee);
        }

        String comment = automatic ? AUTOMATIC_SYNC_COMMENT : MANUAL_SYNC_COMMENT;
        int checked = 0;
        int updated = 0;
        int deactivated = 0;
        int unchanged = 0;
        int skippedInactive = 0;
        List<SyncResultDto.ToHandle> toHandle = new ArrayList<>();

        // 2. Chaque formateur interne, l'un après l'autre
        for (Trainer trainer : trainerRepository.findBySalesforceEmployeeIdIsNotNull()) {
            try {
                // Déjà inactif : jamais réactivé automatiquement (l'admin décide)
                if (!statusHistoryService.isTrainerActive(trainer.getId())) {
                    skippedInactive++;
                    continue;
                }
                checked++;

                SalesforceEmployee employee = employeesById.get(trainer.getSalesforceEmployeeId());
                if (employee == null) {
                    // Plus actif dans Salesforce (ou supprimé) : même règle que la désactivation manuelle
                    trainerService.deactivateFromSalesforce(trainer.getId(), today, comment);
                    deactivated++;
                } else if (trainerService.updateFromSalesforce(trainer.getId(), employee)) {
                    updated++;
                } else {
                    unchanged++;
                }
            } catch (BusinessException e) {
                // Bloqué par une session proche, email déjà utilisé, pas d'email… : à traiter par l'admin
                toHandle.add(new SyncResultDto.ToHandle(trainer.getId(), nameOf(trainer), e.getMessage()));
            } catch (RuntimeException e) {
                // Erreur inattendue : détail dans le journal, message simple dans le résumé
                log.error("Salesforce sync failed for trainer {}", trainer.getId(), e);
                toHandle.add(new SyncResultDto.ToHandle(trainer.getId(), nameOf(trainer),
                        "Unexpected error (see the server log)"));
            }
        }
        return new SyncResultDto(checked, updated, deactivated, unchanged, skippedInactive, toHandle);
    }

    // Sécurité : une liste vide (requête mal configurée…) désactiverait TOUS les formateurs internes
    private void checkNotEmpty(List<SalesforceEmployee> employees) {
        if (employees == null || employees.isEmpty()) {
            throw new BusinessException("Salesforce returned no active employee: nothing was changed");
        }
    }

    private String nameOf(Trainer trainer) {
        return trainer.getFirstName() + " " + trainer.getLastName();
    }
}
