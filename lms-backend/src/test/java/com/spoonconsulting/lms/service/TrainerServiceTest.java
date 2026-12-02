package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.InternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.InternalTrainerUpdateRequest;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.dto.trainer.TrainerProfileDto;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import com.spoonconsulting.lms.salesforce.SalesforceClient;
import com.spoonconsulting.lms.salesforce.SalesforceEmployee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires des formateurs internes, SANS base ni Salesforce (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    private static final String SF_ID = "005000000000001AAA";
    private static final Short INTERNAL_TYPE_ID = 1;
    private static final Short EXTERNAL_TYPE_ID = 2;

    @Mock private TrainerListViewRepository trainerListViewRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private CountryRepository countryRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private AuditService auditService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private SalesforceClient salesforceClient;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainingSessionRepository trainingSessionRepository;
    @Mock private TrainingListViewRepository trainingListViewRepository;
    @Mock private SessionListViewRepository sessionListViewRepository;
    @Mock private TrainingService trainingService;
    @Mock private TrainingSessionService trainingSessionService;

    @InjectMocks private TrainerService trainerService;

    // Sans Spring, application.yaml n'est pas lu : même délai que la configuration (2 jours)
    @BeforeEach
    void setUpNoticeDays() {
        ReflectionTestUtils.setField(trainerService, "noticeDays", 2);
    }

    // Un employé lu dans Salesforce (email avec des majuscules, pays Mauritius)
    private SalesforceEmployee employee(String country) {
        return new SalesforceEmployee(SF_ID, "EMP-1001", "Andry", "Rabe", "Andry.Rabe@Spoon.MU",
                "+230 5 123 4567", "Senior Salesforce Developer", "Delivery", country);
    }

    private InternalTrainerRequest request() {
        return new InternalTrainerRequest(SF_ID, " Salesforce Development ");
    }

    // Règle : un employé déjà formateur ne peut pas être importé une 2e fois
    @Test
    void createInternal_employeeAlreadyTrainer_isRefused() {
        when(salesforceClient.findActiveEmployee(SF_ID)).thenReturn(employee("Mauritius"));
        when(trainerRepository.existsBySalesforceEmployeeId(SF_ID)).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.createInternal(request()));
        assertEquals("This employee is already registered as a trainer", error.getMessage());
        verify(trainerRepository, never()).save(any());
    }

    // Règle : le pays de l'employé doit exister dans le LMS
    @Test
    void createInternal_unknownCountry_isRefused() {
        when(salesforceClient.findActiveEmployee(SF_ID)).thenReturn(employee("Atlantis"));
        when(countryRepository.findByNameIgnoreCase("Atlantis")).thenReturn(Optional.empty());

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.createInternal(request()));
        assertEquals("The country \"Atlantis\" of this employee does not exist in the LMS", error.getMessage());
        verify(trainerRepository, never()).save(any());
    }

    // Règle : l'email ne doit pas être déjà utilisé par un autre formateur
    @Test
    void createInternal_emailAlreadyUsed_isRefused() {
        when(salesforceClient.findActiveEmployee(SF_ID)).thenReturn(employee("Mauritius"));
        when(trainerRepository.existsByEmailIgnoreCase("Andry.Rabe@Spoon.MU")).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.createInternal(request()));
        assertEquals("This email is already used by another trainer", error.getMessage());
        verify(trainerRepository, never()).save(any());
    }

    // Création réussie : formateur INTERNAL avec les informations de Salesforce, statut ACTIVE
    @Test
    void createInternal_validEmployee_savesInternalTrainerAndActivatesIt() {
        Country mauritius = mock(Country.class);
        when(mauritius.getId()).thenReturn(2L);
        when(salesforceClient.findActiveEmployee(SF_ID)).thenReturn(employee("Mauritius"));
        when(countryRepository.findByNameIgnoreCase("Mauritius")).thenReturn(Optional.of(mauritius));
        when(referenceDataService.getId("trainerTypes", "INTERNAL")).thenReturn(INTERNAL_TYPE_ID);
        when(trainerRepository.save(any(Trainer.class))).thenAnswer(invocation -> {
            Trainer trainer = invocation.getArgument(0);
            trainer.setId(10L);
            return trainer;
        });

        trainerService.createInternal(request());

        // Le formateur enregistré
        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        verify(trainerRepository).save(captor.capture());
        Trainer saved = captor.getValue();
        assertEquals(INTERNAL_TYPE_ID, saved.getTrainerTypeId());
        assertEquals("andry.rabe@spoon.mu", saved.getEmail());
        assertEquals(2L, saved.getCountryId());
        assertEquals("Salesforce Development", saved.getSpecialty());
        assertNull(saved.getCompanyId());
        assertEquals(SF_ID, saved.getSalesforceEmployeeId());

        // Statut de départ : ACTIVE
        verify(statusHistoryService).changeTrainerStatus(10L, "ACTIVE");
    }

    // Règle : l'adresse des internes refuse un formateur externe
    @Test
    void updateInternal_externalTrainer_isRefused() {
        Trainer external = new Trainer();
        external.setTrainerTypeId(EXTERNAL_TYPE_ID);
        when(trainerRepository.findById(3L)).thenReturn(Optional.of(external));
        when(referenceDataService.getId("trainerTypes", "INTERNAL")).thenReturn(INTERNAL_TYPE_ID);

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.updateInternal(3L, new InternalTrainerUpdateRequest("Test")));
        assertEquals("Only an internal trainer can be updated here", error.getMessage());
        verify(trainerRepository, never()).save(any());
    }

    // ---------- FICHE D'UN FORMATEUR ----------

    // Formateur inexistant → 404
    @Test
    void getProfile_unknownTrainer_throwsNotFound() {
        when(trainerListViewRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> trainerService.getProfile(99L));
    }

    // Formateur avec 2 formations et 1 session : les lignes viennent des vues, formations triées par titre
    @Test
    void getProfile_trainerWithTrainingsAndSession_returnsAllRows() {
        TrainerListView trainer = mock(TrainerListView.class);
        when(trainer.getId()).thenReturn(5L);
        when(trainerListViewRepository.findById(5L)).thenReturn(Optional.of(trainer));

        // Formations : ids lus dans training_trainer, lignes lues dans v_training_list (triées par titre)
        TrainingListView apex = mock(TrainingListView.class);
        when(apex.getTitle()).thenReturn("Apex Basics");
        TrainingListView java = mock(TrainingListView.class);
        when(java.getTitle()).thenReturn("Java Advanced");
        when(trainingRepository.findIdsByTrainerId(5L)).thenReturn(List.of(2L, 1L));
        when(trainingListViewRepository.findByIdInOrderByTitleAsc(List.of(2L, 1L))).thenReturn(List.of(apex, java));

        // Session : id lu dans session_trainer, ligne lue dans v_session_list
        SessionListView session = mock(SessionListView.class);
        when(session.getId()).thenReturn(7L);
        when(trainingSessionRepository.findIdsByTrainerId(5L)).thenReturn(List.of(7L));
        when(sessionListViewRepository.findByIdInOrderByStartDateDesc(List.of(7L))).thenReturn(List.of(session));

        TrainerProfileDto profile = trainerService.getProfile(5L);

        assertEquals(5L, profile.trainer().id());
        assertEquals(2, profile.trainings().size());
        assertEquals("Apex Basics", profile.trainings().get(0).title());
        assertEquals("Java Advanced", profile.trainings().get(1).title());
        assertEquals(1, profile.sessions().size());
        assertEquals(7L, profile.sessions().get(0).id());
    }
    // ---------- DÉSACTIVATION D'UN FORMATEUR ----------

    private static final Long TRAINER_ID = 10L;
    private final LocalDate today = LocalDate.now();

    // Un formateur actif (externe si companyId n'est pas null), avec ces sessions et ces formations
    private void givenActiveTrainer(Long companyId, List<SessionListView> sessions, List<Long> trainingIds) {
        Trainer trainer = new Trainer();
        trainer.setId(TRAINER_ID);
        trainer.setCompanyId(companyId);
        lenient().when(trainerRepository.findById(TRAINER_ID)).thenReturn(Optional.of(trainer));
        lenient().when(statusHistoryService.isTrainerActive(TRAINER_ID)).thenReturn(true);

        List<Long> sessionIds = new ArrayList<>();
        for (SessionListView session : sessions) {
            sessionIds.add(session.getId());
        }
        lenient().when(trainingSessionRepository.findIdsByTrainerId(TRAINER_ID)).thenReturn(sessionIds);
        lenient().when(sessionListViewRepository.findByIdInOrderByStartDateDesc(sessionIds)).thenReturn(sessions);
        lenient().when(trainingRepository.findIdsByTrainerId(TRAINER_ID)).thenReturn(trainingIds);
    }

    // Une ligne de la vue v_session_list (l'entité n'a que des getters : on la mocke)
    private SessionListView session(Long id, String statusCode, LocalDate start, LocalDate end) {
        SessionListView view = mock(SessionListView.class);
        lenient().when(view.getId()).thenReturn(id);
        lenient().when(view.getStatusCode()).thenReturn(statusCode);
        lenient().when(view.getStartDate()).thenReturn(start);
        lenient().when(view.getEndDate()).thenReturn(end);
        return view;
    }

    // Vérifie qu'aucun changement n'a été fait (désactivation refusée)
    private void verifyNothingChanged() {
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
        verify(trainingSessionService, never()).removeTrainer(anyLong(), anyLong());
        verify(trainingService, never()).unassignTrainer(anyLong(), anyLong());
    }

    // Règle : une session en cours bloque la désactivation
    @Test
    void deactivate_trainerWithSessionInProgress_isRefused() {
        givenActiveTrainer(null, List.of(session(100L, "IN_PROGRESS", today.minusDays(1), today.plusDays(1))), List.of());

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.setActive(TRAINER_ID, false));

        assertTrue(error.getMessage().startsWith("This trainer cannot be deactivated"));
        verifyNothingChanged();
    }

    // Règle : une session planifiée aujourd'hui, demain ou après-demain bloque la désactivation
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void deactivate_trainerWithSessionWithinTwoDays_isRefused(int daysFromToday) {
        LocalDate date = today.plusDays(daysFromToday);
        givenActiveTrainer(null, List.of(session(100L, "PLANNED", date, date)), List.of());

        assertThrows(BusinessException.class, () -> trainerService.setActive(TRAINER_ID, false));
        verifyNothingChanged();
    }

    // Règle : une session dans 3 jours ne bloque pas (le formateur en est retiré)
    @Test
    void deactivate_trainerWithSessionInThreeDays_isAccepted() {
        LocalDate date = today.plusDays(3);
        givenActiveTrainer(null, List.of(session(100L, "PLANNED", date, date)), List.of());

        trainerService.setActive(TRAINER_ID, false);

        verify(trainingSessionService).removeTrainer(100L, TRAINER_ID);
        verify(statusHistoryService).changeTrainerStatus(TRAINER_ID, "INACTIVE");
    }

    // Cascade : retiré des sessions planifiées futures et de ses formations, puis INACTIVE ;
    // les sessions COMPLETED et CANCELLED gardent leurs formateurs
    @Test
    void deactivate_removesTrainerFromFutureSessionsAndTrainings() {
        givenActiveTrainer(null, List.of(
                session(100L, "PLANNED", today.plusDays(10), today.plusDays(11)),
                session(101L, "COMPLETED", today.minusDays(20), today.minusDays(19)),
                session(102L, "CANCELLED", today.plusDays(5), today.plusDays(6))
        ), List.of(7L, 8L));

        trainerService.setActive(TRAINER_ID, false);

        verify(trainingSessionService).removeTrainer(100L, TRAINER_ID);
        verify(trainingSessionService, never()).removeTrainer(eq(101L), anyLong());
        verify(trainingSessionService, never()).removeTrainer(eq(102L), anyLong());
        verify(trainingService).unassignTrainer(7L, TRAINER_ID);
        verify(trainingService).unassignTrainer(8L, TRAINER_ID);
        verify(statusHistoryService).changeTrainerStatus(TRAINER_ID, "INACTIVE");
    }

    // ---------- RÉACTIVATION D'UN FORMATEUR ----------

    // Règle : un formateur externe dont l'entreprise est inactive ne peut pas être réactivé
    @Test
    void activate_externalTrainerOfInactiveCompany_isRefused() {
        givenActiveTrainer(1L, List.of(), List.of());
        lenient().when(statusHistoryService.isTrainerActive(TRAINER_ID)).thenReturn(false);
        lenient().when(statusHistoryService.isCompanyActive(1L)).thenReturn(false);

        BusinessException error = assertThrows(BusinessException.class,
                () -> trainerService.setActive(TRAINER_ID, true));

        assertTrue(error.getMessage().contains("is inactive: reactivate it first"));
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
    }

    // Un formateur interne (sans entreprise) peut toujours être réactivé
    @Test
    void activate_internalTrainer_isAccepted() {
        givenActiveTrainer(null, List.of(), List.of());
        lenient().when(statusHistoryService.isTrainerActive(TRAINER_ID)).thenReturn(false);

        trainerService.setActive(TRAINER_ID, true);

        verify(statusHistoryService).changeTrainerStatus(TRAINER_ID, "ACTIVE");
    }
}
