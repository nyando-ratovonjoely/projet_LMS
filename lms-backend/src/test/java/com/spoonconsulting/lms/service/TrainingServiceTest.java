package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.CompetencyRepository;
import com.spoonconsulting.lms.repository.LearningPathRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires des règles métier des formations, SANS base de données :
// les repositories et les autres services sont remplacés par des "faux" (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    // Faux objets : ils ne font rien, sauf ce qu'on leur dit de répondre avec when(...)
    @Mock private TrainingRepository trainingRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private AuditService auditService;
    @Mock private TrainingListViewRepository trainingListViewRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private CompetencyRepository competencyRepository;
    @Mock private SessionListViewRepository sessionListViewRepository;
    @Mock private LearningPathRepository learningPathRepository;

    // Le vrai service testé, construit avec les faux objets ci-dessus
    @InjectMocks private TrainingService trainingService;

    // Règle : une formation sans aucune leçon ne peut pas être publiée
    @Test
    void publish_trainingWithoutLesson_isRefused() {
        // Préparation : une formation en brouillon, sans module ni leçon
        Training training = new Training();
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(training));
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("DRAFT");

        // Action + vérification : la publication est refusée avec le bon message
        BusinessException error = assertThrows(BusinessException.class, () -> trainingService.publish(1L));
        assertEquals("Cannot publish a training without any lesson", error.getMessage());

        // Et aucun nouveau statut n'a été enregistré
        verify(statusHistoryService, never()).changeTrainingStatus(anyLong(), anyString());
    }

    // Règle : une formation déjà archivée ne peut pas être archivée une deuxième fois
    @Test
    void archive_alreadyArchivedTraining_isRefused() {
        // Préparation : une formation déjà archivée
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("ARCHIVED");

        // Action + vérification
        BusinessException error = assertThrows(BusinessException.class, () -> trainingService.archive(1L));
        assertEquals("This training is already archived", error.getMessage());

        verify(statusHistoryService, never()).changeTrainingStatus(anyLong(), anyString());
    }
}
