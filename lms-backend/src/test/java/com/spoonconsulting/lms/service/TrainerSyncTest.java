package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.trainer.SyncResultDto;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.exception.BusinessException;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

// Synchronisation des formateurs internes avec Salesforce (SalesforceClient simulé, sans base).
// TrainerService est le VRAI service (avec ses dépendances simulées) : les règles sont donc vraiment testées.
@ExtendWith(MockitoExtension.class)
class TrainerSyncTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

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

    private TrainerSyncService syncService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(trainerService, "noticeDays", 2);   // même délai que la configuration
        syncService = new TrainerSyncService(salesforceClient, trainerRepository, statusHistoryService, trainerService);

        // Pays du LMS : Madagascar (id 1) et Mauritius (id 2)
        Country madagascar = mock(Country.class);
        lenient().when(madagascar.getId()).thenReturn(1L);
        Country mauritius = mock(Country.class);
        lenient().when(mauritius.getId()).thenReturn(2L);
        lenient().when(countryRepository.findByNameIgnoreCase("Madagascar")).thenReturn(Optional.of(madagascar));
        lenient().when(countryRepository.findByNameIgnoreCase("Mauritius")).thenReturn(Optional.of(mauritius));
    }

    // ---------- OUTILS ----------

    // Un formateur interne enregistré dans le LMS
    private Trainer trainer(Long id, String salesforceId, boolean active) {
        Trainer trainer = new Trainer();
        trainer.setId(id);
        trainer.setFirstName("Hery");
        trainer.setLastName("Andria");
        trainer.setEmail("hery.andria@spoon.com");
        trainer.setPhone("+261 34 00 000 01");
        trainer.setCountryId(1L);
        trainer.setSpecialty("Apex Development");
        trainer.setSalesforceEmployeeId(salesforceId);
        lenient().when(trainerRepository.findById(id)).thenReturn(Optional.of(trainer));
        lenient().when(statusHistoryService.isTrainerActive(id)).thenReturn(active);
        return trainer;
    }

    // Son User Salesforce (mêmes valeurs par défaut que le formateur ci-dessus)
    private static SalesforceEmployee employee(String salesforceId, String email, String phone, String country) {
        return new SalesforceEmployee(salesforceId, "EMP-1001", "Hery", "Andria", email, phone,
                "Senior Salesforce Architect", "Delivery", country);
    }

    private static SalesforceEmployee sameEmployee(String salesforceId) {
        return employee(salesforceId, "hery.andria@spoon.com", "+261 34 00 000 01", "Madagascar");
    }

    private void givenSalesforce(SalesforceEmployee... employees) {
        when(salesforceClient.findActiveEmployees()).thenReturn(List.of(employees));
    }

    private void givenInternalTrainers(Trainer... trainers) {
        when(trainerRepository.findBySalesforceEmployeeIdIsNotNull()).thenReturn(List.of(trainers));
    }

    // ---------- MISE À JOUR ----------

    // Le téléphone a changé dans Salesforce : mis à jour, historique du contenu (logUpdate)
    @Test
    void changedPhone_isUpdatedAndTraced() {
        Trainer trainer = trainer(1L, "SF1", true);
        givenInternalTrainers(trainer);
        givenSalesforce(employee("SF1", "hery.andria@spoon.com", "+261 34 99 999 99", "Madagascar"));

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(1, result.checked());
        assertEquals(1, result.updated());
        assertEquals("+261 34 99 999 99", trainer.getPhone());
        verify(trainerRepository).save(trainer);
        verify(auditService).logUpdate(eq(AuditedEntity.TRAINER), eq(1L), any(), any());
    }

    // Rien n'a changé : ni enregistrement, ni historique
    @Test
    void sameValues_areUnchanged() {
        Trainer trainer = trainer(1L, "SF1", true);
        givenInternalTrainers(trainer);
        givenSalesforce(sameEmployee("SF1"));

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(1, result.unchanged());
        assertEquals(0, result.updated());
        verify(trainerRepository, never()).save(any());
        verify(auditService, never()).logUpdate(any(), any(), any(), any());
    }

    // La spécialité n'est jamais modifiée (elle appartient au LMS), même quand le poste Salesforce change
    @Test
    void specialty_isNeverModified() {
        Trainer trainer = trainer(1L, "SF1", true);
        givenInternalTrainers(trainer);
        givenSalesforce(new SalesforceEmployee("SF1", "EMP-1001", "Hery", "Andriamanana", "hery.andria@spoon.com",
                "+261 34 00 000 01", "Head of Delivery", "Delivery", "Mauritius"));

        syncService.synchronize(false, TODAY);

        assertEquals("Andriamanana", trainer.getLastName());
        assertEquals(2L, trainer.getCountryId());
        assertEquals("Apex Development", trainer.getSpecialty());
    }

    // Pays inconnu dans le LMS : le pays actuel est gardé, le reste est mis à jour
    @Test
    void unknownCountry_keepsTheCurrentCountry() {
        Trainer trainer = trainer(1L, "SF1", true);
        givenInternalTrainers(trainer);
        givenSalesforce(employee("SF1", "hery.andria@spoon.com", "+261 34 99 999 99", "Atlantis"));

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(1, result.updated());
        assertEquals(1L, trainer.getCountryId());
        assertEquals("+261 34 99 999 99", trainer.getPhone());
    }

    // Nouvel email déjà utilisé par un autre formateur : ce formateur n'est PAS modifié, et il est à traiter
    @Test
    void emailUsedByAnotherTrainer_isNotModifiedAndToHandle() {
        Trainer trainer = trainer(1L, "SF1", true);
        givenInternalTrainers(trainer);
        givenSalesforce(employee("SF1", "lova.randria@spoon.com", "+261 34 99 999 99", "Madagascar"));
        when(trainerRepository.existsByEmailIgnoreCaseAndIdNot("lova.randria@spoon.com", 1L)).thenReturn(true);

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(1, result.toHandle().size());
        assertEquals("This email is already used by another trainer", result.toHandle().get(0).reason());
        assertEquals("hery.andria@spoon.com", trainer.getEmail());
        assertEquals("+261 34 00 000 01", trainer.getPhone());
        verify(trainerRepository, never()).save(any());
    }

    // ---------- DÉSACTIVATION ----------

    // Absent de Salesforce (compte inactif ou supprimé), sans session proche : désactivé, commentaire de nuit
    @Test
    void absentFromSalesforce_isDeactivatedWithTheNightComment() {
        givenInternalTrainers(trainer(1L, "SF1", true), trainer(2L, "SF2", true));
        givenSalesforce(sameEmployee("SF2"));

        SyncResultDto result = syncService.synchronize(true, TODAY);

        assertEquals(1, result.deactivated());
        assertEquals(1, result.unchanged());
        verify(statusHistoryService).changeTrainerStatus(1L, "INACTIVE", TrainerSyncService.AUTOMATIC_SYNC_COMMENT);
    }

    // Avec le bouton : le commentaire "Salesforce sync" (l'auteur est l'admin connecté)
    @Test
    void manualSync_usesTheManualComment() {
        givenInternalTrainers(trainer(1L, "SF1", true), trainer(2L, "SF2", true));
        givenSalesforce(sameEmployee("SF2"));

        syncService.synchronize(false, TODAY);

        verify(statusHistoryService).changeTrainerStatus(1L, "INACTIVE", TrainerSyncService.MANUAL_SYNC_COMMENT);
    }

    // Absent de Salesforce, mais il anime une session demain : il reste actif, et il est à traiter
    @Test
    void absentButLeadsASessionSoon_staysActiveAndToHandle() {
        givenInternalTrainers(trainer(1L, "SF1", true), trainer(2L, "SF2", true));
        givenSalesforce(sameEmployee("SF2"));
        SessionListView tomorrow = mock(SessionListView.class);
        lenient().when(tomorrow.getStatusCode()).thenReturn("PLANNED");
        lenient().when(tomorrow.getStartDate()).thenReturn(TODAY.plusDays(1));
        lenient().when(tomorrow.getEndDate()).thenReturn(TODAY.plusDays(1));
        when(trainingSessionRepository.findIdsByTrainerId(1L)).thenReturn(List.of(50L));
        when(sessionListViewRepository.findByIdInOrderByStartDateDesc(List.of(50L))).thenReturn(List.of(tomorrow));

        SyncResultDto result = syncService.synchronize(true, TODAY);

        assertEquals(0, result.deactivated());
        assertEquals(1, result.toHandle().size());
        assertTrue(result.toHandle().get(0).reason().startsWith("No longer active in Salesforce, but leads a session"));
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString(), anyString());
        verify(trainingService, never()).unassignTrainer(anyLong(), anyLong());
    }

    // Déjà inactif : jamais réactivé ni modifié, même si son compte Salesforce est actif ; compté à part
    @Test
    void inactiveTrainer_isNeverReactivated() {
        Trainer trainer = trainer(1L, "SF1", false);
        givenInternalTrainers(trainer);
        givenSalesforce(employee("SF1", "hery.andria@spoon.com", "+261 34 99 999 99", "Madagascar"));

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(1, result.skippedInactive());
        assertEquals(0, result.checked());
        assertEquals("+261 34 00 000 01", trainer.getPhone());
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString(), anyString());
        verify(trainerRepository, never()).save(any());
    }

    // ---------- SALESFORCE ET ERREURS ----------

    // Salesforce indisponible : l'erreur remonte, aucun formateur n'est lu ni modifié
    @Test
    void salesforceUnavailable_changesNothing() {
        when(salesforceClient.findActiveEmployees())
                .thenThrow(new BusinessException("Salesforce is unavailable. Please try again later"));

        BusinessException error = assertThrows(BusinessException.class, () -> syncService.synchronize(false, TODAY));

        assertEquals("Salesforce is unavailable. Please try again later", error.getMessage());
        verify(trainerRepository, never()).findBySalesforceEmployeeIdIsNotNull();
        verify(trainerRepository, never()).save(any());
    }

    // Sécurité : une liste vide désactiverait tout le monde → refus, rien n'est modifié
    @Test
    void emptyEmployeeList_changesNothing() {
        when(salesforceClient.findActiveEmployees()).thenReturn(List.of());

        assertThrows(BusinessException.class, () -> syncService.synchronize(true, TODAY));
        verify(trainerRepository, never()).findBySalesforceEmployeeIdIsNotNull();
    }

    // Une erreur inattendue sur un formateur n'empêche pas de traiter les autres
    @Test
    void errorOnOneTrainer_doesNotStopTheOthers() {
        Trainer broken = trainer(1L, "SF1", true);
        Trainer second = trainer(2L, "SF2", true);
        givenInternalTrainers(broken, second);
        when(trainerRepository.findById(1L)).thenThrow(new IllegalStateException("database error"));
        givenSalesforce(sameEmployee("SF1"),
                employee("SF2", "hery.andria@spoon.com", "+261 34 99 999 99", "Madagascar"));

        SyncResultDto result = syncService.synchronize(false, TODAY);

        assertEquals(2, result.checked());
        assertEquals(1, result.updated());
        assertEquals(1, result.toHandle().size());
        assertEquals(1L, result.toHandle().get(0).trainerId());
        assertEquals("Unexpected error (see the server log)", result.toHandle().get(0).reason());
        assertEquals("+261 34 99 999 99", second.getPhone());
    }
}
