package com.spoonconsulting.lms.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Une question QCM : un énoncé, 4 réponses, et l'indice de la bonne réponse (0 à 3).
// Même forme pour la réponse de l'IA et pour les corrections de l'admin.
// L'énoncé, les réponses et la bonne réponse peuvent être VIDES à l'enregistrement (quiz rempli en
// plusieurs fois) : c'est la VALIDATION qui exige un quiz complet (QuizService.checkComplete).
public record QuestionData(

        String statement,

        @NotNull(message = "Answers are required")
        @Size(min = 4, max = 4, message = "Each question must have exactly 4 answers")
        List<@Size(max = 500, message = "Answer: 500 characters maximum") String> answers,

        // null = pas encore de bonne réponse choisie
        @Min(value = 0, message = "Invalid correct answer")
        @Max(value = 3, message = "Invalid correct answer")
        Integer correctIndex
) {
}
