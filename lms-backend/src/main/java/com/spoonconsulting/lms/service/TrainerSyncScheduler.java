package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.SyncResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Décide seulement QUAND synchroniser les formateurs internes avec Salesforce (les règles sont dans
// TrainerSyncService) : chaque nuit, à l'heure de la configuration, si l'interrupteur est activé
@Component
public class TrainerSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(TrainerSyncScheduler.class);

    private final TrainerSyncService trainerSyncService;
    private final boolean enabled;

    public TrainerSyncScheduler(TrainerSyncService trainerSyncService,
                                @Value("${lms.salesforce.sync.enabled}") boolean enabled) {
        this.trainerSyncService = trainerSyncService;
        this.enabled = enabled;
    }

    // Chaque nuit (lms.salesforce.sync.cron) ; sans admin connecté : les changements n'ont pas d'auteur
    @Scheduled(cron = "${lms.salesforce.sync.cron}")
    public void everyNight() {
        if (!enabled) {
            log.info("Salesforce sync: disabled (lms.salesforce.sync.enabled = false)");
            return;
        }
        // Une erreur (Salesforce indisponible…) est journalisée sans faire planter l'application
        try {
            SyncResultDto result = trainerSyncService.synchronize(true);
            log.info("Salesforce sync: {} checked, {} updated, {} deactivated, {} unchanged, {} skipped (inactive), {} to handle",
                    result.checked(), result.updated(), result.deactivated(), result.unchanged(),
                    result.skippedInactive(), result.toHandle().size());
            for (SyncResultDto.ToHandle item : result.toHandle()) {
                log.warn("Salesforce sync - to handle: {} (trainer {}): {}", item.name(), item.trainerId(), item.reason());
            }
        } catch (Exception e) {
            log.error("Salesforce sync failed: nothing was changed", e);
        }
    }
}
