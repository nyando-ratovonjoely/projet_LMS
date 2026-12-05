package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.session.SessionRequest;
import com.spoonconsulting.lms.entity.Room;
import com.spoonconsulting.lms.entity.Trainer;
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
import com.spoonconsulting.lms.entity.view.SessionListView;
import org.mockito.InOrder;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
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

    // Règle : on ne retire un formateur que d'une session planifiée
    @Test
    void removeTrainer_sessionNotPlanned_isRefused() {
        TrainingSession session = new TrainingSession();
        session.getTrainerIds().add(10L);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(statusHistoryService.getSessionStatusCode(1L)).thenReturn("IN_PROGRESS");

        assertThrows(BusinessException.class, () -> sessionService.removeTrainer(1L, 10L));
        verify(auditService, never()).logUpdate(any(), any(), any(), any());
    }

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

    // ---------- STATUTS AUTOMATIQUES (date fixe : 10/11/2026) ----------

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 10);
    private static final String COMMENT = TrainingSessionService.AUTOMATIC_COMMENT;

    // Une ligne de la vue v_session_list (lenient : une date peut ne pas être lue selon le cas)
    private SessionListView session(Long id, LocalDate start, LocalDate end) {
        SessionListView view = mock(SessionListView.class);
        lenient().when(view.getId()).thenReturn(id);
        lenient().when(view.getStartDate()).thenReturn(start);
        lenient().when(view.getEndDate()).thenReturn(end);
        return view;
    }

    // Les sessions renvoyées par la vue pour chaque statut
    private void givenSessions(List<SessionListView> inProgress, List<SessionListView> planned) {
        when(sessionListViewRepository.findByStatusCode("IN_PROGRESS")).thenReturn(inProgress);
        when(sessionListViewRepository.findByStatusCode("PLANNED")).thenReturn(planned);
    }

    // IN_PROGRESS terminée la veille → COMPLETED
    @Test
    void autoStatus_inProgressEndedYesterday_isCompleted() {
        givenSessions(List.of(session(1L, TODAY.minusDays(3), TODAY.minusDays(1))), List.of());

        assertEquals(1, sessionService.updateStatusesFromDates(TODAY));
        verify(statusHistoryService).changeSessionStatus(1L, "COMPLETED", COMMENT);
    }

    // IN_PROGRESS qui se termine aujourd'hui → reste IN_PROGRESS jusqu'à demain
    @Test
    void autoStatus_inProgressEndingToday_isUnchanged() {
        givenSessions(List.of(session(1L, TODAY.minusDays(2), TODAY)), List.of());

        assertEquals(0, sessionService.updateStatusesFromDates(TODAY));
        verify(statusHistoryService, never()).changeSessionStatus(anyLong(), anyString(), anyString());
    }

    // PLANNED qui commence aujourd'hui → IN_PROGRESS seulement
    @Test
    void autoStatus_plannedStartingToday_isInProgressOnly() {
        givenSessions(List.of(), List.of(session(2L, TODAY, TODAY.plusDays(2))));

        assertEquals(1, sessionService.updateStatusesFromDates(TODAY));
        verify(statusHistoryService).changeSessionStatus(2L, "IN_PROGRESS", COMMENT);
        verify(statusHistoryService, never()).changeSessionStatus(2L, "COMPLETED", COMMENT);
    }

    // PLANNED aux dates entièrement passées → IN_PROGRESS puis COMPLETED (deux lignes, dans l'ordre)
    @Test
    void autoStatus_plannedFullyPast_isInProgressThenCompleted() {
        givenSessions(List.of(), List.of(session(3L, TODAY.minusDays(5), TODAY.minusDays(2))));

        assertEquals(2, sessionService.updateStatusesFromDates(TODAY));
        InOrder inOrder = inOrder(statusHistoryService);
        inOrder.verify(statusHistoryService).changeSessionStatus(3L, "IN_PROGRESS", COMMENT);
        inOrder.verify(statusHistoryService).changeSessionStatus(3L, "COMPLETED", COMMENT);
    }

    // PLANNED dans le futur → aucun changement
    @Test
    void autoStatus_plannedInFuture_isUnchanged() {
        givenSessions(List.of(), List.of(session(4L, TODAY.plusDays(1), TODAY.plusDays(3))));

        assertEquals(0, sessionService.updateStatusesFromDates(TODAY));
        verify(statusHistoryService, never()).changeSessionStatus(anyLong(), anyString(), anyString());
    }

    // Plusieurs sessions : le nombre de changements renvoyé est juste (1 + 2 + 0)
    @Test
    void autoStatus_mixedSessions_returnsTotalNumberOfChanges() {
        givenSessions(
                List.of(session(1L, TODAY.minusDays(3), TODAY.minusDays(1))),
                List.of(session(3L, TODAY.minusDays(5), TODAY.minusDays(2)),
                        session(4L, TODAY.plusDays(1), TODAY.plusDays(3))));

        assertEquals(3, sessionService.updateStatusesFromDates(TODAY));
    }

    // ---------- REPLANIFICATION ----------

    // Session annulée dont la formation est publiée, avec la date de début donnée
    private void givenCancelledSession(LocalDate startDate) {
        TrainingSession session = new TrainingSession();
        session.setTrainingId(7L);
        session.setStartDate(startDate);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(statusHistoryService.getSessionStatusCode(1L)).thenReturn("CANCELLED");
        when(statusHistoryService.getTrainingStatusCode(7L)).thenReturn("PUBLISHED");
    }

    // Règle : une session dont le début est déjà passé n'est pas replanifiée (pas de ligne PLANNED)
    @Test
    void replan_startDateAlreadyPassed_isRefused() {
        givenCancelledSession(LocalDate.now().minusDays(1));

        BusinessException error = assertThrows(BusinessException.class, () -> sessionService.replan(1L));
        assertEquals("Cannot replan: the start date of this session has already passed. Create a new session instead",
                error.getMessage());
        verify(statusHistoryService, never()).changeSessionStatus(anyLong(), anyString());
    }

    // Une session qui commence aujourd'hui ou plus tard est replanifiée
    @Test
    void replan_startDateTodayOrLater_isPlanned() {
        givenCancelledSession(LocalDate.now());

        sessionService.replan(1L);

        verify(statusHistoryService).changeSessionStatus(1L, "PLANNED");
    }

    // ---------- SALLE ET FORMATEURS DÉJÀ PRIS (sessions annulées ignorées) ----------

    private static final LocalDate START = LocalDate.now().plusDays(30);
    private static final LocalDate END = START.plusDays(1);

    // Une autre session de la vue, avec son statut, sa salle et sa formation
    private SessionListView otherSession(Long id, LocalDate start, LocalDate end, String status) {
        SessionListView view = session(id, start, end);
        lenient().when(view.getStatusCode()).thenReturn(status);
        lenient().when(view.getRoomName()).thenReturn("Antananarivo Meeting Room");
        lenient().when(view.getTrainingTitle()).thenReturn("Salesforce Flow Automation");
        return view;
    }

    // Une formation publiée (id 1) et une salle 5 dans le pays 1, en présentiel (mode 1)
    // (lenient : le statut de la formation n'est relu qu'à la création)
    private SessionRequest givenFaceToFaceRequest() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        lenient().when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
        when(referenceDataService.getCode("deliveryModes", (short) 1)).thenReturn("FACE_TO_FACE");
        Room room = mock(Room.class);
        when(room.getCountryId()).thenReturn(1L);
        when(room.getCapacity()).thenReturn(50);
        when(roomRepository.findById(5L)).thenReturn(Optional.of(room));
        return new SessionRequest(1L, START, END, (short) 1, 10, null, 1L, 5L, List.of());
    }

    // Règle : la salle est déjà réservée par une session qui chevauche ces dates
    @Test
    void create_roomAlreadyBooked_isRefused() {
        SessionRequest request = givenFaceToFaceRequest();
        List<SessionListView> others = List.of(otherSession(3L, END, END.plusDays(2), "PLANNED"));
        when(sessionListViewRepository.findByRoomId(5L)).thenReturn(others);

        BusinessException error = assertThrows(BusinessException.class, () -> sessionService.create(request));
        assertEquals("The room \"Antananarivo Meeting Room\" is already booked from " + END + " to "
                + END.plusDays(2) + " (session \"Salesforce Flow Automation\")", error.getMessage());
        verify(sessionRepository, never()).save(any());
    }

    // Une session annulée ne bloque pas la salle ; une session qui finit la veille non plus
    @Test
    void create_roomUsedByCancelledOrEarlierSession_isAccepted() {
        SessionRequest request = givenFaceToFaceRequest();
        List<SessionListView> others = List.of(
                otherSession(3L, START, END, "CANCELLED"),
                otherSession(4L, START.minusDays(3), START.minusDays(1), "PLANNED"));
        when(sessionListViewRepository.findByRoomId(5L)).thenReturn(others);
        when(sessionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        sessionService.create(request);

        verify(sessionRepository).save(any());
    }

    // Règle : un formateur n'anime pas deux sessions aux mêmes dates
    @Test
    void create_trainerAlreadyBusy_isRefused() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(statusHistoryService.getTrainingStatusCode(1L)).thenReturn("PUBLISHED");
        when(referenceDataService.getCode("deliveryModes", (short) 2)).thenReturn("VIRTUAL");
        Trainer trainer = new Trainer();
        trainer.setFirstName("Jean");
        trainer.setLastName("Randria");
        when(trainerRepository.findById(10L)).thenReturn(Optional.of(trainer));
        when(statusHistoryService.isTrainerActive(10L)).thenReturn(true);
        when(sessionRepository.findIdsByTrainerId(10L)).thenReturn(List.of(3L));
        List<SessionListView> others = List.of(otherSession(3L, START.minusDays(1), START, "IN_PROGRESS"));
        when(sessionListViewRepository.findByIdInOrderByStartDateDesc(List.of(3L))).thenReturn(others);
        SessionRequest request = new SessionRequest(1L, START, END, (short) 2, 10,
                "https://meet.example.com/abc", null, null, List.of(10L));

        BusinessException error = assertThrows(BusinessException.class, () -> sessionService.create(request));
        assertEquals("The trainer Jean Randria already leads a session from " + START.minusDays(1) + " to "
                + START + " (session \"Salesforce Flow Automation\")", error.getMessage());
        verify(sessionRepository, never()).save(any());
    }

    // Modification : la session ne se bloque pas elle-même (sa propre réservation est ignorée)
    @Test
    void update_ownRoomBooking_isIgnored() {
        SessionRequest request = givenFaceToFaceRequest();
        TrainingSession existing = new TrainingSession();
        existing.setTrainingId(1L);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(statusHistoryService.getSessionStatusCode(1L)).thenReturn("PLANNED");
        List<SessionListView> others = List.of(otherSession(1L, START, END, "PLANNED"));
        when(sessionListViewRepository.findByRoomId(5L)).thenReturn(others);

        sessionService.update(1L, request);

        verify(auditService).logUpdate(any(), any(), any(), any());
    }

    // Replanification : refusée si la salle a été réservée entre-temps par une autre session
    @Test
    void replan_roomBookedMeanwhile_isRefused() {
        TrainingSession session = new TrainingSession();
        session.setTrainingId(7L);
        session.setStartDate(START);
        session.setEndDate(END);
        session.setRoomId(5L);
        when(sessionRepository.findById(1L)).thenReturn(Optional.of(session));
        when(statusHistoryService.getSessionStatusCode(1L)).thenReturn("CANCELLED");
        when(statusHistoryService.getTrainingStatusCode(7L)).thenReturn("PUBLISHED");
        List<SessionListView> others = List.of(otherSession(2L, START, START, "PLANNED"));
        when(sessionListViewRepository.findByRoomId(5L)).thenReturn(others);

        assertThrows(BusinessException.class, () -> sessionService.replan(1L));
        verify(statusHistoryService, never()).changeSessionStatus(anyLong(), anyString());
    }
}
