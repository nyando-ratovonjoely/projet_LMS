package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.ai.QuizAiClient;
import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.dto.quiz.QuizUpdateRequest;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires des règles du quiz, SANS base de données, SANS fichiers et SANS vraie IA (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock private QuizRepository quizRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private AuditService auditService;
    @Mock private QuizAiClient quizAiClient;
    @Mock private FileStorageService fileStorageService;

    @InjectMocks private QuizService quizService;

    // Sans Spring, application.yaml n'est pas lu : on donne les mêmes valeurs que la configuration
    @BeforeEach
    void setUpRules() {
        ReflectionTestUtils.setField(quizService, "questionsPerHour", 2);
        ReflectionTestUtils.setField(quizService, "minQuestions", 5);
        ReflectionTestUtils.setField(quizService, "minutesPerQuestion", 1.5);
        ReflectionTestUtils.setField(quizService, "maxPdfSizeMb", 10);
        ReflectionTestUtils.setField(quizService, "maxQuestions", 100);
    }

    // Une formation avec un module et une leçon de "minutes" minutes
    private Training trainingWithLesson(int minutes) {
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
        return training;
    }

    // "count" questions valides (4 réponses, une correcte)
    private List<QuestionData> validQuestions(int count) {
        List<QuestionData> questions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            questions.add(new QuestionData("Question " + i, List.of("A", "B", "C", "D"), 0));
        }
        return questions;
    }

    // Règle : un quiz ne peut être généré qu'une seule fois
    @Test
    void generate_whenQuizAlreadyExists_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(trainingWithLesson(60)));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.generate(1L));
        assertEquals("A quiz has already been generated for this training", error.getMessage());

        // L'IA n'a même pas été appelée
        verify(quizAiClient, never()).generateQuestions(anyString(), anyList(), anyInt());
    }

    // Règle : une formation sans leçon ne peut pas avoir de quiz
    @Test
    void generate_trainingWithoutLesson_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("DRAFT");

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.generate(1L));
        assertEquals("The training must have at least one lesson to generate a quiz", error.getMessage());
    }

    // Calcul : 210 minutes de leçons → 7 questions (2 par heure) et 11 minutes (1,5 min par question)
    @Test
    void generate_computesQuestionsAndDurationFromLessons() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(trainingWithLesson(210)));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
        when(referenceDataService.getCode("lessonTypes", (short) 1)).thenReturn("THEORY");
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(7))).thenReturn(validQuestions(7));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L);

        // On récupère le quiz enregistré pour vérifier le calcul
        ArgumentCaptor<Quiz> saved = ArgumentCaptor.forClass(Quiz.class);
        verify(quizRepository).save(saved.capture());
        assertEquals(7, saved.getValue().getNumberOfQuestions());
        assertEquals(11, saved.getValue().getDurationMinutes());
        assertEquals(7, saved.getValue().getQuestions().size());
    }

    // Les PDF importés de la formation sont bien envoyés à l'IA
    @Test
    void generate_sendsUploadedPdfsToAi() {
        Training training = trainingWithLesson(60);
        LessonAttachment pdf = new LessonAttachment();
        pdf.setName("course.pdf");
        pdf.setFileUrl("/files/course.pdf");
        training.getModules().get(0).getLessons().get(0).getAttachments().add(pdf);

        byte[] pdfContent = "%PDF-test".getBytes();
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
        when(referenceDataService.getCode("lessonTypes", (short) 1)).thenReturn("THEORY");
        when(fileStorageService.readPdf("/files/course.pdf")).thenReturn(pdfContent);
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(5))).thenReturn(validQuestions(5));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L);

        // L'IA a reçu exactement ce PDF
        verify(quizAiClient).generateQuestions(anyString(), eq(List.of(pdfContent)), eq(5));
    }

    // Règle : un quiz validé ne peut plus être modifié
    @Test
    void update_validatedQuiz_isRefused() {
        Quiz quiz = new Quiz();
        quiz.setId(5L);
        quiz.setNumberOfQuestions(5);
        when(quizRepository.findByTrainingId(1L)).thenReturn(Optional.of(quiz));
        when(statusHistoryService.getQuizStatusCode(5L)).thenReturn("VALIDATED");

        QuizUpdateRequest request = new QuizUpdateRequest(validQuestions(5));
        BusinessException error = assertThrows(BusinessException.class, () -> quizService.update(1L, request));
        assertEquals("A validated quiz cannot be modified", error.getMessage());
    }
    // ---------- GÉNÉRATION PAR L'IA : ORIGINE ET VÉRIFICATION ----------

    // La génération écrit son origine dans l'historique des statuts
    @Test
    void generate_writesGeneratedByAiInStatusHistory() {
        givenTrainingReadyForQuiz(trainingWithLesson(60));
        when(referenceDataService.getCode("lessonTypes", (short) 1)).thenReturn("THEORY");
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(5))).thenReturn(validQuestions(5));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.generate(1L);

        verify(statusHistoryService).changeQuizStatus(any(), eq("GENERATED"), eq("Generated by AI"));
    }

    // Une réponse INCOMPLÈTE de l'IA reste refusée (rien n'est enregistré)
    @Test
    void generate_incompleteAiResponse_isRefused() {
        givenTrainingReadyForQuiz(trainingWithLesson(60));
        when(referenceDataService.getCode("lessonTypes", (short) 1)).thenReturn("THEORY");
        List<QuestionData> questions = validQuestions(5);
        questions.set(2, new QuestionData("Question 2", List.of("A", "", "C", "D"), 0));
        when(quizAiClient.generateQuestions(anyString(), anyList(), eq(5))).thenReturn(questions);

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.generate(1L));
        assertTrue(error.getMessage().startsWith("The AI response is not valid"));
        verify(quizRepository, never()).save(any(Quiz.class));
    }

    // ---------- CRÉATION MANUELLE ----------

    // Formation existante, sans quiz, non archivée
    private void givenTrainingReadyForQuiz(Training training) {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
    }

    // 210 minutes de leçons → 7 questions VIDES et 11 minutes, statut GENERATED "Created manually", sans l'IA
    @Test
    void createManually_createsEmptyQuestionsWithComputedDuration() {
        givenTrainingReadyForQuiz(trainingWithLesson(210));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.createManually(1L);

        ArgumentCaptor<Quiz> saved = ArgumentCaptor.forClass(Quiz.class);
        verify(quizRepository).save(saved.capture());
        Quiz quiz = saved.getValue();
        assertEquals(7, quiz.getNumberOfQuestions());
        assertEquals(11, quiz.getDurationMinutes());
        assertEquals(7, quiz.getQuestions().size());
        for (QuizQuestion question : quiz.getQuestions()) {
            assertEquals("", question.getStatement());
            assertEquals(4, question.getAnswers().size());
            for (QuizAnswer answer : question.getAnswers()) {
                assertEquals("", answer.getText());
                assertFalse(answer.getCorrect());   // aucune bonne réponse choisie
            }
        }
        verify(statusHistoryService).changeQuizStatus(any(), eq("GENERATED"), eq("Created manually"));
        verify(quizAiClient, never()).generateQuestions(anyString(), anyList(), anyInt());
    }

    // Refus : un quiz existe déjà (créé à la main ou par l'IA)
    @Test
    void createManually_whenQuizAlreadyExists_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(trainingWithLesson(60)));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(true);

        assertThrows(BusinessException.class, () -> quizService.createManually(1L));
        verify(quizRepository, never()).save(any(Quiz.class));
    }

    // Refus : la formation n'a pas de leçon
    @Test
    void createManually_trainingWithoutLesson_isRefused() {
        givenTrainingReadyForQuiz(new Training());

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.createManually(1L));
        assertEquals("The training must have at least one lesson to generate a quiz", error.getMessage());
    }

    // Refus : la formation est archivée
    @Test
    void createManually_archivedTraining_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(trainingWithLesson(60)));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("ARCHIVED");

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.createManually(1L));
        assertEquals("Cannot generate a quiz for an archived training", error.getMessage());
    }

    // ---------- ENREGISTREMENT PARTIEL ET VALIDATION COMPLÈTE ----------

    // Un quiz GENERATED de 5 questions, dont la question 3 est remplacée par "incomplete" (null = toutes complètes)
    private Quiz storedQuiz(QuestionData incomplete) {
        Quiz quiz = new Quiz();
        quiz.setId(5L);
        quiz.setNumberOfQuestions(5);
        List<QuestionData> questions = validQuestions(5);
        if (incomplete != null) {
            questions.set(2, incomplete);
        }
        for (int qi = 0; qi < questions.size(); qi++) {
            QuestionData data = questions.get(qi);
            QuizQuestion question = new QuizQuestion();
            question.setStatement(data.statement());
            question.setPosition(qi + 1);
            for (int i = 0; i < 4; i++) {
                QuizAnswer answer = new QuizAnswer();
                answer.setText(data.answers().get(i));
                answer.setCorrect(data.correctIndex() != null && i == data.correctIndex());
                answer.setPosition(i + 1);
                question.getAnswers().add(answer);
            }
            quiz.getQuestions().add(question);
        }
        when(quizRepository.findByTrainingId(1L)).thenReturn(Optional.of(quiz));
        when(statusHistoryService.getQuizStatusCode(5L)).thenReturn("GENERATED");
        return quiz;
    }

    // L'enregistrement d'un quiz à moitié rempli est accepté (l'admin reviendra plus tard)
    @Test
    void update_incompleteQuiz_isAccepted() {
        storedQuiz(null);
        List<QuestionData> questions = validQuestions(5);
        questions.set(1, new QuestionData("", List.of("", "", "", ""), null));
        questions.set(3, new QuestionData("Half done", List.of("A", "", "", ""), null));

        assertDoesNotThrow(() -> quizService.update(1L, new QuizUpdateRequest(questions)));
        verify(auditService).logUpdate(any(), any(), any(), any());
    }

    // Validation refusée : une question sans énoncé
    @Test
    void validate_questionWithoutStatement_isRefused() {
        storedQuiz(new QuestionData("", List.of("A", "B", "C", "D"), 0));

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.validate(1L));
        assertEquals("question 3 must have a statement", error.getMessage());
        verify(statusHistoryService, never()).changeQuizStatus(anyLong(), eq("VALIDATED"));
    }

    // Validation refusée : une réponse vide
    @Test
    void validate_emptyAnswer_isRefused() {
        storedQuiz(new QuestionData("Question 2", List.of("A", "B", "", "D"), 0));

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.validate(1L));
        assertEquals("every answer of question 3 must have a text", error.getMessage());
    }

    // Validation refusée : pas de bonne réponse choisie
    @Test
    void validate_noCorrectAnswer_isRefused() {
        storedQuiz(new QuestionData("Question 2", List.of("A", "B", "C", "D"), null));

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.validate(1L));
        assertEquals("question 3 must have one correct answer", error.getMessage());
    }

    // Validation acceptée : quiz complet
    @Test
    void validate_completeQuiz_isAccepted() {
        storedQuiz(null);

        quizService.validate(1L);

        verify(statusHistoryService).changeQuizStatus(5L, "VALIDATED");
    }
}
