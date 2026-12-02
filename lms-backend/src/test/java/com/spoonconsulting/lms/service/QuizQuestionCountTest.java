package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.ai.QuizAiClient;
import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.dto.quiz.QuizUpdateRequest;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.Quiz;
import com.spoonconsulting.lms.entity.QuizAnswer;
import com.spoonconsulting.lms.entity.QuizQuestion;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.file.FileStorageService;
import com.spoonconsulting.lms.repository.QuizRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Nombre de questions modifiable : choisi à la création (IA, à la main) et changé pendant la relecture
@ExtendWith(MockitoExtension.class)
class QuizQuestionCountTest {

    @Mock private QuizRepository quizRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private AuditService auditService;
    @Mock private QuizAiClient quizAiClient;
    @Mock private FileStorageService fileStorageService;
    @Mock private QuizExcelService quizExcelService;

    @InjectMocks private QuizService quizService;

    // Mêmes valeurs que la configuration (lms.quiz.*)
    @BeforeEach
    void setUpRules() {
        ReflectionTestUtils.setField(quizService, "questionsPerHour", 2);
        ReflectionTestUtils.setField(quizService, "minQuestions", 5);
        ReflectionTestUtils.setField(quizService, "minutesPerQuestion", 1.5);
        ReflectionTestUtils.setField(quizService, "maxPdfSizeMb", 10);
        ReflectionTestUtils.setField(quizService, "maxQuestions", 100);
        ReflectionTestUtils.setField(quizService, "aiMaxQuestions", 50);
    }

    // ---------- OUTILS ----------

    // Formation 1 publiée, sans quiz, avec une leçon de "minutes" minutes
    private void givenTrainingReadyForQuiz(int minutes) {
        Lesson lesson = new Lesson();
        lesson.setTitle("Lesson 1");
        lesson.setLessonTypeId((short) 1);
        lesson.setDurationMinutes(minutes);
        TrainingModule module = new TrainingModule();
        module.setTitle("Module 1");
        module.getLessons().add(lesson);
        Training training = new Training();
        training.setTitle("Salesforce Basics");
        training.getModules().add(module);

        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
    }

    // "count" questions complètes
    private static List<QuestionData> questions(int count) {
        List<QuestionData> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(new QuestionData("Question " + i, List.of("A", "B", "C", "D"), 0));
        }
        return result;
    }

    // Quiz 5 enregistré (formation 1), 5 questions complètes, au statut donné
    private Quiz storedQuiz(String statusCode) {
        Quiz quiz = new Quiz();
        quiz.setId(5L);
        quiz.setNumberOfQuestions(5);
        quiz.setDurationMinutes(8);
        for (int qi = 1; qi <= 5; qi++) {
            QuizQuestion question = new QuizQuestion();
            question.setStatement("Question " + qi);
            question.setPosition(qi);
            for (int i = 0; i < 4; i++) {
                QuizAnswer answer = new QuizAnswer();
                answer.setText("Answer " + i);
                answer.setCorrect(i == 0);
                answer.setPosition(i + 1);
                answer.setQuestion(question);
                question.getAnswers().add(answer);
            }
            question.setQuiz(quiz);
            quiz.getQuestions().add(question);
        }
        when(quizRepository.findByTrainingId(1L)).thenReturn(Optional.of(quiz));
        when(statusHistoryService.getQuizStatusCode(5L)).thenReturn(statusCode);
        return quiz;
    }

    private Quiz savedQuiz() {
        ArgumentCaptor<Quiz> saved = ArgumentCaptor.forClass(Quiz.class);
        verify(quizRepository).save(saved.capture());
        return saved.getValue();
    }

    // ---------- NOMBRE CHOISI À LA CRÉATION ----------

    // IA : 8 questions demandées (au lieu des 5 calculées pour 60 min) → l'IA reçoit 8, durée 12 min
    @Test
    void generate_withChosenNumber_asksThatNumberToAi() {
        givenTrainingReadyForQuiz(60);
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(8))).thenReturn(questions(8));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L, 8);

        assertEquals(8, savedQuiz().getNumberOfQuestions());
        assertEquals(12, savedQuiz().getDurationMinutes());
    }

    // L'IA doit toujours renvoyer exactement le nombre demandé
    @Test
    void generate_aiReturnsAnotherNumber_isRefused() {
        givenTrainingReadyForQuiz(60);
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(8))).thenReturn(questions(6));

        assertThrows(BusinessException.class, () -> quizService.generate(1L, 8));
        verify(quizRepository, never()).save(any(Quiz.class));
    }

    // À la main : 12 questions vides, 18 minutes
    @Test
    void createManually_withChosenNumber_createsThatManyQuestions() {
        givenTrainingReadyForQuiz(60);
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.createManually(1L, 12);

        Quiz quiz = savedQuiz();
        assertEquals(12, quiz.getNumberOfQuestions());
        assertEquals(18, quiz.getDurationMinutes());
        assertEquals(12, quiz.getQuestions().size());
    }

    // Sans nombre : le calcul par défaut (210 min → 7 questions, 11 min), pour l'IA comme à la main
    @Test
    void withoutNumber_theComputedNumberIsKept() {
        givenTrainingReadyForQuiz(210);
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(7))).thenReturn(questions(7));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L, null);

        assertEquals(7, savedQuiz().getNumberOfQuestions());
        assertEquals(11, savedQuiz().getDurationMinutes());
    }

    // Refus : 0 question (IA et à la main), plus de 50 pour l'IA, plus de 100 à la main
    @Test
    void outOfLimits_areRefusedWithAClearMessage() {
        givenTrainingReadyForQuiz(60);

        assertEquals("The number of questions must be between 1 and 50 for a quiz generated by AI",
                assertThrows(BusinessException.class, () -> quizService.generate(1L, 0)).getMessage());
        assertEquals("The number of questions must be between 1 and 50 for a quiz generated by AI",
                assertThrows(BusinessException.class, () -> quizService.generate(1L, 51)).getMessage());
        assertEquals("The number of questions must be between 1 and 100 for a quiz",
                assertThrows(BusinessException.class, () -> quizService.createManually(1L, 0)).getMessage());
        assertEquals("The number of questions must be between 1 and 100 for a quiz",
                assertThrows(BusinessException.class, () -> quizService.createManually(1L, 101)).getMessage());

        verify(quizAiClient, never()).generateQuestions(anyString(), anyList(), anyInt());
        verify(quizRepository, never()).save(any(Quiz.class));
    }

    // L'IA peut demander jusqu'à 50, la création manuelle jusqu'à 100
    @Test
    void limits_areInclusive() {
        givenTrainingReadyForQuiz(60);
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(50))).thenReturn(questions(50));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L, 50);

        assertEquals(50, savedQuiz().getNumberOfQuestions());
    }

    // ---------- NOMBRE CHANGÉ PENDANT LA RELECTURE ----------

    // Ajout d'une question vide : 5 → 6 questions, 8 → 9 minutes, modification tracée
    @Test
    void update_addedQuestion_recomputesNumberAndDuration() {
        Quiz quiz = storedQuiz("GENERATED");
        List<QuestionData> questions = questions(5);
        questions.add(new QuestionData("", List.of("", "", "", ""), null));

        quizService.update(1L, new QuizUpdateRequest(questions));

        assertEquals(6, quiz.getNumberOfQuestions());
        assertEquals(9, quiz.getDurationMinutes());
        assertEquals(6, quiz.getQuestions().size());
        verify(auditService).logUpdate(any(), any(), any(), any());
    }

    // Suppression : 5 → 4 questions, positions continues 1, 2, 3, 4
    @Test
    void update_removedQuestion_keepsContinuousPositions() {
        Quiz quiz = storedQuiz("GENERATED");
        List<QuestionData> questions = questions(5);
        questions.remove(2);   // la 3e question est supprimée

        quizService.update(1L, new QuizUpdateRequest(questions));

        assertEquals(4, quiz.getNumberOfQuestions());
        assertEquals(6, quiz.getDurationMinutes());
        for (int i = 0; i < 4; i++) {
            assertEquals(i + 1, quiz.getQuestions().get(i).getPosition());
        }
        assertEquals("Question 4", quiz.getQuestions().get(2).getStatement());
    }

    // Refus : 0 question, ou plus de 100
    @Test
    void update_zeroOrMoreThan100Questions_isRefused() {
        storedQuiz("GENERATED");

        assertEquals("The quiz must contain between 1 and 100 questions", assertThrows(BusinessException.class,
                () -> quizService.update(1L, new QuizUpdateRequest(List.of()))).getMessage());
        assertEquals("The quiz must contain between 1 and 100 questions", assertThrows(BusinessException.class,
                () -> quizService.update(1L, new QuizUpdateRequest(questions(101)))).getMessage());
        verify(auditService, never()).logUpdate(any(), any(), any(), any());
    }

    // Un quiz validé ne change plus (même pour ajouter une question)
    @Test
    void update_validatedQuiz_isRefused() {
        storedQuiz("VALIDATED");
        List<QuestionData> questions = questions(6);

        assertThrows(BusinessException.class, () -> quizService.update(1L, new QuizUpdateRequest(questions)));
        verify(auditService, never()).logUpdate(any(), any(), any(), any());
    }

    // Une question ajoutée et laissée vide bloque la validation (message habituel)
    @Test
    void validate_withAddedEmptyQuestion_isRefused() {
        Quiz quiz = storedQuiz("GENERATED");
        List<QuestionData> questions = questions(5);
        questions.add(new QuestionData("", List.of("", "", "", ""), null));
        quizService.update(1L, new QuizUpdateRequest(questions));

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.validate(1L));

        assertEquals("question 6 must have a statement", error.getMessage());
        assertEquals(6, quiz.getNumberOfQuestions());
        verify(statusHistoryService, never()).changeQuizStatus(any(), eq("VALIDATED"));
    }
}
