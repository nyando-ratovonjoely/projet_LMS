package com.spoonconsulting.lms.ai;

import com.spoonconsulting.lms.dto.quiz.QuestionData;

import java.util.List;

// Générateur de questions par une IA.
// Le service ne connaît que cette interface : on peut changer de fournisseur
// (fausse IA, Gemini, Claude...) sans toucher aux règles de gestion.
public interface QuizAiClient {

    // Génère "numberOfQuestions" questions QCM (4 réponses, 1 correcte) à partir du contenu de la formation
    List<QuestionData> generateQuestions(String trainingContent, int numberOfQuestions);
}