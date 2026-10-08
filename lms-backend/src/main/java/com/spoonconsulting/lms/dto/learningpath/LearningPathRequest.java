package com.spoonconsulting.lms.dto.learningpath;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

// Données envoyées par le formulaire de parcours (toute la structure en une fois)
public record LearningPathRequest(

        @NotBlank(message = "Learning path name is required")
        @Size(max = 200, message = "Name: 200 characters maximum")
        String name,

        String description,

        @NotEmpty(message = "The learning path must contain at least one section")
        @Valid
        List<SectionRequest> sections
) {

    // Une section et ses formations, dans l'ordre
    public record SectionRequest(
            @NotBlank(message = "Section title is required")
            @Size(max = 200, message = "Section title: 200 characters maximum")
            String title,

            @NotEmpty(message = "Each section must contain at least one training")
            List<Long> trainingIds
    ) {
    }
}