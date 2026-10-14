package com.spoonconsulting.lms.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

// Corrections de l'admin : toutes les questions du quiz, dans l'ordre
public record QuizUpdateRequest(

        @NotEmpty(message = "The quiz must contain questions")
        @Valid
        List<QuestionData> questions
) {
}