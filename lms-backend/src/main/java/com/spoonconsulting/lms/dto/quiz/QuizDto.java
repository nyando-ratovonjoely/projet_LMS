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
        List<QuestionDto> questions
) {

    public record QuestionDto(Long id, String statement, List<AnswerDto> answers) {
    }

    public record AnswerDto(Long id, String text, Boolean correct) {
    }

    // Formation sans quiz : on montre ce qui sera généré
    public static QuizDto notGenerated(int numberOfQuestions, int durationMinutes, int totalLessonMinutes) {
        return new QuizDto(null, "NOT_GENERATED", numberOfQuestions, durationMinutes,
                totalLessonMinutes, null, List.of());
    }

    // Quiz existant, avec ses questions et réponses
    public static QuizDto from(Quiz quiz, String statusCode, int totalLessonMinutes) {
        List<QuestionDto> questions = new ArrayList<>();
        for (QuizQuestion q : quiz.getQuestions()) {
            List<AnswerDto> answers = new ArrayList<>();
            for (QuizAnswer a : q.getAnswers()) {
                answers.add(new AnswerDto(a.getId(), a.getText(), a.getCorrect()));
            }
            questions.add(new QuestionDto(q.getId(), q.getStatement(), answers));
        }
        return new QuizDto(quiz.getId(), statusCode, quiz.getNumberOfQuestions(),
                quiz.getDurationMinutes(), totalLessonMinutes, quiz.getGeneratedAt(), questions);
    }
}