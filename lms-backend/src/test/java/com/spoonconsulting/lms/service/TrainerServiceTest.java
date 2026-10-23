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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

    @InjectMocks private TrainerService trainerService;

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
}
