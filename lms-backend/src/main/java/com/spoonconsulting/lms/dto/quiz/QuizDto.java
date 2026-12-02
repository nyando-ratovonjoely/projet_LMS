package com.spoonconsulting.lms.dto.quiz;

import com.spoonconsulting.lms.entity.Quiz;
import com.spoonconsulting.lms.entity.QuizAnswer;
import com.spoonconsulting.lms.entity.QuizQuestion;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Le quiz d'une formation, tel que Vue le reçoit.
// Sans quiz : statusCode = NOT_GENERATED, avec le nombre de questions et la durée PRÉVUS.
public record QuizDto(
        Long id,
        String statusCode,
        Integer numberOfQuestions,
        Integer durationMinutes,
        Integer totalLessonMinutes,
        Instant generatedAt,
        List<QuestionDto> questions,
        // Limites de la configuration (l'écran ne les écrit pas en dur) : nombre maximum de questions,
        // maximum demandé à l'IA, minutes par question (pour afficher la durée pendant les changements)
        Integer maxQuestions,
        Integer aiMaxQuestions,
        Double minutesPerQuestion
) {

    public record QuestionDto(Long id, String statement, List<AnswerDto> answers) {
    }

    public record AnswerDto(Long id, String text, Boolean correct) {
    }

    // Formation sans quiz : on montre ce qui sera généré (sans les limites)
    public static QuizDto notGenerated(int numberOfQuestions, int durationMinutes, int totalLessonMinutes) {
        return notGenerated(numberOfQuestions, durationMinutes, totalLessonMinutes, null, null, null);
    }

    // Formation sans quiz : ce qui sera généré, avec les limites (champ « Number of questions »)
    public static QuizDto notGenerated(int numberOfQuestions, int durationMinutes, int totalLessonMinutes,
                                       Integer maxQuestions, Integer aiMaxQuestions, Double minutesPerQuestion) {
        return new QuizDto(null, "NOT_GENERATED", numberOfQuestions, durationMinutes,
                totalLessonMinutes, null, List.of(), maxQuestions, aiMaxQuestions, minutesPerQuestion);
    }

    // Quiz existant, avec ses questions et réponses
    public static QuizDto from(Quiz quiz, String statusCode, int totalLessonMinutes,
                               Integer maxQuestions, Integer aiMaxQuestions, Double minutesPerQuestion) {
        List<QuestionDto> questions = new ArrayList<>();
        for (QuizQuestion q : quiz.getQuestions()) {
            List<AnswerDto> answers = new ArrayList<>();
            for (QuizAnswer a : q.getAnswers()) {
                answers.add(new AnswerDto(a.getId(), a.getText(), a.getCorrect()));
            }
            questions.add(new QuestionDto(q.getId(), q.getStatement(), answers));
        }
        return new QuizDto(quiz.getId(), statusCode, quiz.getNumberOfQuestions(),
                quiz.getDurationMinutes(), totalLessonMinutes, quiz.getGeneratedAt(), questions,
                maxQuestions, aiMaxQuestions, minutesPerQuestion);
    }
}