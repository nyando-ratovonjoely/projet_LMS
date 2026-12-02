package com.spoonconsulting.lms.dto.activity;

import java.time.LocalDate;

// Les filtres demandés par le frontend (tous facultatifs)
public record ActivityLogQuery(
        String admin,           // id d'un admin, ou "SYSTEM"
        String entityType,      // COMPANY, TRAINER, TRAINING, LEARNING_PATH, TRAINING_SESSION, QUIZ, ADMIN
        String action,          // CREATED, UPDATED ou STATUS
        LocalDate from,         // incluse
        LocalDate to,           // incluse
        String search,          // texte cherché dans le nom de l'élément
        Integer page,           // à partir de 1
        Integer size
) {
}
