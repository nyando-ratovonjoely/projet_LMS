package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.ai.QuizAiClient;
import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.entity.Lesson;
import com.spoonconsulting.lms.entity.Quiz;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingModule;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests de l'import d'un quiz Excel dans QuizService (le fichier est simulé : QuizExcelService est un mock)
@ExtendWith(MockitoExtension.class)
class QuizImportTest {

    @Mock private QuizRepository quizRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private AuditService auditService;
    @Mock private QuizAiClient quizAiClient;
    @Mock private FileStorageService fileStorageService;
    @Mock private QuizExcelService quizExcelService;

    @InjectMocks private QuizService quizService;

    private final MockMultipartFile file =
            new MockMultipartFile("file", "quiz.xlsx", "application/octet-stream", new byte[]{1});

    // Mêmes règles que la configuration
    @BeforeEach
    void setUpRules() {
        ReflectionTestUtils.setField(quizService, "questionsPerHour", 2);
        ReflectionTestUtils.setField(quizService, "minQuestions", 5);
        ReflectionTestUtils.setField(quizService, "minutesPerQuestion", 1.5);
        ReflectionTestUtils.setField(quizService, "maxPdfSizeMb", 10);
    }

    // Formation 1 : publiée, sans quiz, avec une leçon de "minutes" minutes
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

    // Fichier valide de 7 questions (formation de 60 min : l'IA en ferait 5) → 7 questions, 11 minutes,
    // GENERATED "Imported from Excel" + historique du contenu
    @Test
    void validFile_savesQuizWithFileCountAndDuration() {
        givenTrainingReadyForQuiz(60);
        when(quizExcelService.readQuestions(file)).thenReturn(questions(7));
        when(quizRepository.save(any(Quiz.class))).thenAnswer(call -> call.getArgument(0));

        quizService.importFromExcel(1L, file);

        ArgumentCaptor<Quiz> saved = ArgumentCaptor.forClass(Quiz.class);
        verify(quizRepository).save(saved.capture());
        assertEquals(7, saved.getValue().getNumberOfQuestions());
        assertEquals(11, saved.getValue().getDurationMinutes());   // 7 × 1,5 = 10,5 → 11
        assertEquals(7, saved.getValue().getQuestions().size());
        verify(statusHistoryService).changeQuizStatus(any(), eq("GENERATED"), eq("Imported from Excel"));
        verify(auditService).logCreate(eq(AuditedEntity.QUIZ), any(), any());
        verify(quizAiClient, never()).generateQuestions(anyString(), any(), anyInt());
    }

    // Une erreur dans le fichier : rien n'est enregistré, l'erreur (avec ses détails) remonte telle quelle
    @Test
    void invalidFile_savesNothing() {
        givenTrainingReadyForQuiz(60);
        BusinessException fileError = new BusinessException("The file contains 1 error. Nothing was imported.",
                List.of("Line 2: the question is empty"));
        when(quizExcelService.readQuestions(file)).thenThrow(fileError);

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.importFromExcel(1L, file));

        assertEquals(List.of("Line 2: the question is empty"), error.getDetails());
        verify(quizRepository, never()).save(any(Quiz.class));
        verify(statusHistoryService, never()).changeQuizStatus(any(), anyString(), anyString());
    }

    // Règle : un seul quiz par formation → refus AVANT de lire le fichier
    @Test
    void quizAlreadyExists_isRefusedWithoutReadingTheFile() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class, () -> quizService.importFromExcel(1L, file));

        assertEquals("A quiz has already been generated for this training", error.getMessage());
        verify(quizExcelService, never()).readQuestions(any());
        verify(quizRepository, never()).save(any(Quiz.class));
    }

    // Mêmes conditions que les autres modes : formation archivée refusée
    @Test
    void archivedTraining_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("ARCHIVED");

        assertThrows(BusinessException.class, () -> quizService.importFromExcel(1L, file));
        verify(quizExcelService, never()).readQuestions(any());
    }

    // Mêmes conditions que les autres modes : formation sans leçon refusée
    @Test
    void trainingWithoutLesson_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(quizRepository.existsByTrainingId(1L)).thenReturn(false);
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");

        assertThrows(BusinessException.class, () -> quizService.importFromExcel(1L, file));
        verify(quizExcelService, never()).readQuestions(any());
    }
}
