package com.spoonconsulting.lms.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

// Décide seulement QUAND mettre à jour les statuts des sessions (les règles sont dans
// TrainingSessionService) : chaque nuit à 00:05, et une fois au démarrage pour rattraper
// les jours où le serveur était éteint
@Component
@RequiredArgsConstructor
public class SessionStatusScheduler {

    private static final Logger log = LoggerFactory.getLogger(SessionStatusScheduler.class);

    private final TrainingSessionService sessionService;

    // Chaque nuit, à l'heure de la configuration (lms.sessions.status-update-cron)
    @Scheduled(cron = "${lms.sessions.status-update-cron}")
    public void everyNight() {
        run();
    }

    // Au démarrage de l'application
    @EventListener(ApplicationReadyEvent.class)
    public void atStartup() {
        run();
    }

    // Une erreur est journalisée sans faire planter l'application (nouvel essai la nuit suivante)
    private void run() {
        try {
            int changes = sessionService.updateStatusesFromDates(LocalDate.now());
            log.info("Automatic session statuses: {} change(s)", changes);
        } catch (Exception e) {
            log.error("Automatic session statuses failed", e);
        }
    }
}
