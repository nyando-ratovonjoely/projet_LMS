package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.history.HistoryDto;
import com.spoonconsulting.lms.dto.history.TimelineEntryDto;
import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.status.TrainerStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingSessionStatusHistory;
import com.spoonconsulting.lms.entity.status.TrainingStatusHistory;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.LearningPathRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Tests de l'historique simple (chronologie), SANS base (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class HistoryTimelineServiceTest {

    // Statuts (id → code / libellé), comme dans les tables de référence
    private static final Map<Short, String[]> TRAINING_STATUSES = Map.of(
            (short) 1, new String[]{"DRAFT", "Draft"},
            (short) 2, new String[]{"PUBLISHED", "Published"},
            (short) 3, new String[]{"ARCHIVED", "Archived"});
    private static final Map<Short, String[]> SESSION_STATUSES = Map.of(
            (short) 1, new String[]{"PLANNED", "Planned"},
            (short) 2, new String[]{"IN_PROGRESS", "In Progress"},
            (short) 4, new String[]{"CANCELLED", "Cancelled"});
    private static final Map<Short, String[]> ACTIVATION_STATUSES = Map.of(
            (short) 1, new String[]{"ACTIVE", "Active"},
            (short) 2, new String[]{"INACTIVE", "Inactive"});

    @Mock private AuditService auditService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private AdminRepository adminRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private LearningPathRepository learningPathRepository;
    @Mock private TrainingSessionRepository trainingSessionRepository;

    @InjectMocks private HistoryTimelineService historyTimelineService;

    // Date fixe + n minutes (pour ordonner les actions)
    private Instant at(int minutes) {
        return Instant.parse("2026-10-20T09:00:00Z").plusSeconds(minutes * 60L);
    }

    // Les libellés et codes des statuts sont lus dans la "base" (les Maps ci-dessus)
    private void givenStatuses(Map<Short, String[]> statuses) {
        lenient().when(referenceDataService.getCode(anyString(), any()))
                .thenAnswer(invocation -> statuses.get((Short) invocation.getArgument(1))[0]);
        lenient().when(referenceDataService.getLabel(anyString(), any()))
                .thenAnswer(invocation -> statuses.get((Short) invocation.getArgument(1))[1]);
    }

    // L'admin 7 s'appelle Nyando Ratovonjoely
    private void givenAdmin() {
        Admin admin = new Admin();
        admin.setFirstName("Nyando");
        admin.setLastName("Ratovonjoely");
        lenient().when(adminRepository.findById(7L)).thenReturn(Optional.of(admin));
    }

    private TrainingStatusHistory trainingStatus(int minutes, int statusId) {
        TrainingStatusHistory h = mock(TrainingStatusHistory.class);
        lenient().when(h.getChangedAt()).thenReturn(at(minutes));
        lenient().when(h.getStatusId()).thenReturn((short) statusId);
        lenient().when(h.getAdminId()).thenReturn(7L);
        return h;
    }

    private TrainerStatusHistory trainerStatus(int minutes, int statusId) {
        TrainerStatusHistory h = mock(TrainerStatusHistory.class);
        lenient().when(h.getChangedAt()).thenReturn(at(minutes));
        lenient().when(h.getStatusId()).thenReturn((short) statusId);
        lenient().when(h.getAdminId()).thenReturn(7L);
        return h;
    }

    private TrainingSessionStatusHistory sessionStatus(int minutes, int statusId, Long adminId, String comment) {
        TrainingSessionStatusHistory h = mock(TrainingSessionStatusHistory.class);
        lenient().when(h.getChangedAt()).thenReturn(at(minutes));
        lenient().when(h.getStatusId()).thenReturn((short) statusId);
        lenient().when(h.getAdminId()).thenReturn(adminId);
        lenient().when(h.getComment()).thenReturn(comment);
        return h;
    }

    // Formation créée, modifiée (2 champs), publiée → Published, Updated, Created (sans la ligne DRAFT initiale)
    @Test
    void training_createdUpdatedPublished_givesThreeLinesNewestFirst() {
        when(trainingRepository.existsById(1L)).thenReturn(true);
        givenStatuses(TRAINING_STATUSES);
        givenAdmin();
        // Contenu : la vue renvoie l'action la plus récente d'abord, un champ par ligne
        when(auditService.getHistory(AuditedEntity.TRAINING, 1L)).thenReturn(List.of(
                new HistoryDto(2L, at(20), "UPDATE", "Update", "Nyando Ratovonjoely", "title", "A", "B"),
                new HistoryDto(2L, at(20), "UPDATE", "Update", "Nyando Ratovonjoely", "outline", "x", "y"),
                new HistoryDto(1L, at(0), "CREATE", "Create", "Nyando Ratovonjoely", "title", null, "A")));
        // Statuts : DRAFT à la création, puis PUBLISHED
        // (les mocks sont créés AVANT when(...) : Mockito refuse un mock créé pendant un autre stubbing)
        List<TrainingStatusHistory> statuses = List.of(trainingStatus(0, 1), trainingStatus(30, 2));
        when(statusHistoryService.getTrainingStatusHistory(1L)).thenReturn(statuses);

        List<TimelineEntryDto> timeline = historyTimelineService.getTimeline(AuditedEntity.TRAINING, 1L);

        assertEquals(3, timeline.size());
        assertEquals("Published", timeline.get(0).action());
        assertEquals("Draft", timeline.get(0).fromStatus());
        assertEquals("Published", timeline.get(0).toStatus());
        assertEquals("Nyando Ratovonjoely", timeline.get(0).adminName());
        assertEquals("Updated", timeline.get(1).action());
        assertEquals(List.of("title", "outline"), timeline.get(1).changedFields());
        assertEquals("Created", timeline.get(2).action());
        assertEquals(List.of(), timeline.get(2).changedFields());
    }

    // ARCHIVED puis PUBLISHED → Archived puis Republished
    @Test
    void training_archivedThenPublished_isRepublished() {
        when(trainingRepository.existsById(1L)).thenReturn(true);
        givenStatuses(TRAINING_STATUSES);
        givenAdmin();
        when(auditService.getHistory(AuditedEntity.TRAINING, 1L)).thenReturn(List.of());
        List<TrainingStatusHistory> statuses = List.of(
                trainingStatus(0, 1), trainingStatus(10, 2), trainingStatus(20, 3), trainingStatus(30, 2));
        when(statusHistoryService.getTrainingStatusHistory(1L)).thenReturn(statuses);

        List<TimelineEntryDto> timeline = historyTimelineService.getTimeline(AuditedEntity.TRAINING, 1L);

        assertEquals(3, timeline.size());
        assertEquals("Republished", timeline.get(0).action());
        assertEquals("Archived", timeline.get(0).fromStatus());
        assertEquals("Archived", timeline.get(1).action());
        assertEquals("Published", timeline.get(2).action());
    }

    // Session annulée (avec le motif), replanifiée, puis démarrée automatiquement (admin "System")
    @Test
    void session_cancelledWithReason_andAutomaticChange_isSystem() {
        when(trainingSessionRepository.existsById(5L)).thenReturn(true);
        givenStatuses(SESSION_STATUSES);
        givenAdmin();
        when(auditService.getHistory(AuditedEntity.TRAINING_SESSION, 5L)).thenReturn(List.of());
        List<TrainingSessionStatusHistory> statuses = List.of(
                sessionStatus(0, 1, 7L, null),
                sessionStatus(10, 4, 7L, "Trainer unavailable"),
                sessionStatus(20, 1, 7L, null),
                sessionStatus(30, 2, null, TrainingSessionService.AUTOMATIC_COMMENT));
        when(statusHistoryService.getSessionStatusHistory(5L)).thenReturn(statuses);

        List<TimelineEntryDto> timeline = historyTimelineService.getTimeline(AuditedEntity.TRAINING_SESSION, 5L);

        assertEquals(3, timeline.size());
        assertEquals("Started", timeline.get(0).action());
        assertEquals("System", timeline.get(0).adminName());
        assertNull(timeline.get(0).reason());                 // commentaire automatique non affiché
        assertEquals("Replanned", timeline.get(1).action());
        assertEquals("Cancelled", timeline.get(2).action());
        assertEquals("Planned", timeline.get(2).fromStatus());
        assertEquals("Trainer unavailable", timeline.get(2).reason());
    }

    // Formateur désactivé puis réactivé → Reactivated, Deactivated (le statut ACTIVE de création est ignoré)
    @Test
    void trainer_deactivatedThenReactivated_givesTwoStatusLines() {
        when(trainerRepository.existsById(3L)).thenReturn(true);
        givenStatuses(ACTIVATION_STATUSES);
        givenAdmin();
        when(auditService.getHistory(AuditedEntity.TRAINER, 3L)).thenReturn(List.of());
        List<TrainerStatusHistory> statuses = List.of(
                trainerStatus(0, 1), trainerStatus(10, 2), trainerStatus(20, 1));
        when(statusHistoryService.getTrainerStatusHistory(3L)).thenReturn(statuses);

        List<TimelineEntryDto> timeline = historyTimelineService.getTimeline(AuditedEntity.TRAINER, 3L);

        assertEquals(2, timeline.size());
        assertEquals("Reactivated", timeline.get(0).action());
        assertEquals("Inactive", timeline.get(0).fromStatus());
        assertEquals("Active", timeline.get(0).toStatus());
        assertEquals("Deactivated", timeline.get(1).action());
        assertEquals("Nyando Ratovonjoely", timeline.get(1).adminName());
    }

    // Élément non pris en charge (ex : quiz) → 400
    @Test
    void quiz_isNotSupported() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> historyTimelineService.getTimeline(AuditedEntity.QUIZ, 1L));
        assertEquals("History timeline is not available for this element", error.getMessage());
    }
}
