package com.spoonconsulting.lms.dto.quiz;

// Création d'un quiz par l'IA ou à la main : le nombre de questions choisi (facultatif).
// null = le nombre calculé (2 par heure de leçons, minimum 5). Les limites sont vérifiées par QuizService.
public record QuizCreateRequest(
        Integer numberOfQuestions
) {
}
