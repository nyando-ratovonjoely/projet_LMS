package com.spoonconsulting.lms.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Une question QCM : un énoncé, 4 réponses, et l'indice de la bonne réponse (0 à 3).
// Même forme pour la réponse de l'IA et pour les corrections de l'admin.
public record QuestionData(

        @NotBlank(message = "Question statement is required")
        String statement,

        @NotNull(message = "Answers are required")
        @Size(min = 4, max = 4, message = "Each question must have exactly 4 answers")
        List<@NotBlank(message = "Answer text is required")
             @Size(max = 500, message = "Answer: 500 characters maximum") String> answers,

        @NotNull(message = "The correct answer is required")
        @Min(value = 0, message = "Invalid correct answer")
        @Max(value = 3, message = "Invalid correct answer")
        Integer correctIndex
) {
}