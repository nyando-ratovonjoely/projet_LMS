package com.spoonconsulting.lms.dto.learningpath;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// Données envoyées par le formulaire de parcours (toute la structure en une fois)
public record LearningPathRequest(

        @NotBlank(message = "Le nom du parcours est obligatoire")
        @Size(max = 200, message = "Nom : 200 caractères maximum")
        String name,

        String description,

        @NotEmpty(message = "Le parcours doit contenir au moins une section")
        @Valid
        List<SectionRequest> sections
) {

    // Une section et ses formations, dans l'ordre
    public record SectionRequest(
            @NotBlank(message = "Le titre de la section est obligatoire")
            @Size(max = 200, message = "Titre de la section : 200 caractères maximum")
            String title,

            @NotEmpty(message = "Chaque section doit contenir au moins une formation")
            List<Long> trainingIds
    ) {
    }
}