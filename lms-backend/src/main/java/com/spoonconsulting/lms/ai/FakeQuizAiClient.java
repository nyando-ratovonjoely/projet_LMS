package com.spoonconsulting.lms.ai;

import com.spoonconsulting.lms.dto.quiz.QuestionData;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// Fausse IA : renvoie des questions d'exemple, sans appel externe (les PDF sont ignorés).
// Utilisée quand lms.ai.provider = fake (valeur par défaut).
// Sert au développement, et de plan de secours sans Internet (démonstration).
@Component
@ConditionalOnProperty(name = "lms.ai.provider", havingValue = "fake", matchIfMissing = true)
public class FakeQuizAiClient implements QuizAiClient {

    @Override
    public List<QuestionData> generateQuestions(String trainingContent, List<byte[]> pdfDocuments, int numberOfQuestions) {
        List<QuestionData> questions = new ArrayList<>();
        for (int i = 1; i <= numberOfQuestions; i++) {
            questions.add(new QuestionData(
                    "Sample question " + i + " about this training?",
                    List.of("Answer A", "Answer B", "Answer C", "Answer D"),
                    (i - 1) % 4));   // la bonne réponse change d'une question à l'autre
        }
        return questions;
    }
}