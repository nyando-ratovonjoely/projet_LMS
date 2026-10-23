package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.session.SessionRequest;
import com.spoonconsulting.lms.entity.Training;
import com.spoonconsulting.lms.entity.TrainingSession;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.RoomRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires des règles métier des sessions, SANS base de données (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class TrainingSessionServiceTest {

    @Mock private TrainingSessionRepository sessionRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private AuditService auditService;
    @Mock private SessionListViewRepository sessionListViewRepository;

    @InjectMocks private TrainingSessionService sessionService;

    // Règle : une session terminée ne peut pas être annulée
    @Test
    void cancel_completedSession_isRefused() {
        // Préparation : une session au statut COMPLETED
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(new TrainingSession()));
        when(statusHistoryService.getSessionStatusCode(1L)).thenReturn("COMPLETED");

        // Action + vérification
        BusinessException error = assertThrows(BusinessException.class,
                () -> sessionService.cancel(1L, "Trainer unavailable"));
        assertEquals("A completed session cannot be cancelled", error.getMessage());

        // Aucun statut CANCELLED n'a été ajouté
        verify(statusHistoryService, never()).changeSessionStatus(anyLong(), anyString(), anyString());
    }

    // Règle : la date de fin doit être égale ou postérieure à la date de début
    @Test
    void create_endDateBeforeStartDate_isRefused() {
        // Préparation : une formation publiée (les règles précédentes doivent passer)
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");

        // Début dans 10 jours (pas dans le passé), fin dans 5 jours (avant le début)
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = LocalDate.now().plusDays(5);
        SessionRequest request = new SessionRequest(1L, start, end, (short) 2, 10,
                "https://meet.example.com/abc", null, null, List.of());

        // Action + vérification
        BusinessException error = assertThrows(BusinessException.class, () -> sessionService.create(request));
        assertEquals("The end date must be on or after the start date", error.getMessage());

        // Rien n'a été enregistré
        verify(sessionRepository, never()).save(any());
    }
}
