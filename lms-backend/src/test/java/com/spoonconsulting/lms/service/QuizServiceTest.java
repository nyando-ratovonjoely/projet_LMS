package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.ai.QuizAiClient;
import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.dto.quiz.QuizUpdateRequest;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.LessonAttachment;
import com.spoonconsulting.lms.entity.Quiz;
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
}