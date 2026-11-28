package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto;
import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto.TrainerImpact;
import com.spoonconsulting.lms.dto.company.CompanyRequest;
import com.spoonconsulting.lms.dto.company.CompanyTaxIdDto;
import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.TaxIdType;
import com.spoonconsulting.lms.entity.Trainer;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.CompanyListViewRepository;
import com.spoonconsulting.lms.repository.CompanyRepository;
import com.spoonconsulting.lms.repository.CountryRepository;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import com.spoonconsulting.lms.repository.TrainingSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

// Tests unitaires de la désactivation d'une entreprise (blocage et cascade sur ses formateurs),
// SANS base de données (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock private CompanyListViewRepository companyListViewRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private CountryRepository countryRepository;
    @Mock private AuditService auditService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainingSessionRepository trainingSessionRepository;
    @Mock private TrainingListViewRepository trainingListViewRepository;
    @Mock private SessionListViewRepository sessionListViewRepository;
    @Mock private TrainingService trainingService;
    @Mock private TrainingSessionService trainingSessionService;

    @InjectMocks private CompanyService companyService;

    private static final Long COMPANY_ID = 1L;
    private static final Long TRAINER_ID = 10L;
    private final LocalDate today = LocalDate.now();

    // Sans Spring, application.yaml n'est pas lu : même valeur que la configuration (2 jours)
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(companyService, "noticeDays", 2);

        Company company = new Company();
        company.setId(COMPANY_ID);
        company.setName("Mahajanga Tech Partners SARL");
        lenient().when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(company));
        lenient().when(statusHistoryService.isCompanyActive(COMPANY_ID)).thenReturn(true);
    }

    // ---------- PRÉPARATION ----------

    // L'entreprise a un formateur (actif ou non), avec ces sessions et ces formations
    private void givenTrainer(boolean active, List<SessionListView> sessions, List<Long> trainingIds) {
        Trainer trainer = new Trainer();
        trainer.setId(TRAINER_ID);
        trainer.setFirstName("Jean");
        trainer.setLastName("Randria");
        lenient().when(trainerRepository.findByCompanyId(COMPANY_ID)).thenReturn(List.of(trainer));
        lenient().when(statusHistoryService.isTrainerActive(TRAINER_ID)).thenReturn(active);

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
        lenient().when(view.getTrainingTitle()).thenReturn("Salesforce Flow Automation");
        return view;
    }

    // Vérifie qu'aucun changement n'a été fait (désactivation refusée)
    private void verifyNothingChanged() {
        verify(statusHistoryService, never()).changeCompanyStatus(anyLong(), anyString());
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
        verify(trainingSessionService, never()).removeTrainer(anyLong(), anyLong());
        verify(trainingService, never()).unassignTrainer(anyLong(), anyLong());
    }

    // ---------- BLOCAGE ----------

    // Règle 2 : une session en cours bloque la désactivation
    @Test
    void deactivate_trainerWithSessionInProgress_isRefused() {
        givenTrainer(true, List.of(session(100L, "IN_PROGRESS", today.minusDays(1), today.plusDays(1))), List.of());

        BusinessException error = assertThrows(BusinessException.class,
                () -> companyService.setActive(COMPANY_ID, false));

        assertTrue(error.getMessage().startsWith("This company cannot be deactivated"));
        verifyNothingChanged();
    }

    // Règle 2 : une session planifiée aujourd'hui, demain ou après-demain bloque la désactivation
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void deactivate_trainerWithSessionWithinTwoDays_isRefused(int daysFromToday) {
        LocalDate date = today.plusDays(daysFromToday);
        givenTrainer(true, List.of(session(100L, "PLANNED", date, date)), List.of());

        assertThrows(BusinessException.class, () -> companyService.setActive(COMPANY_ID, false));
        verifyNothingChanged();
    }

    // Règle 2 : une session dans 3 jours ne bloque pas (le formateur en est retiré)
    @Test
    void deactivate_trainerWithSessionInThreeDays_isAccepted() {
        LocalDate date = today.plusDays(3);
        givenTrainer(true, List.of(session(100L, "PLANNED", date, date)), List.of());

        companyService.setActive(COMPANY_ID, false);

        verify(trainingSessionService).removeTrainer(100L, TRAINER_ID);
        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "INACTIVE");
    }

    // ---------- CASCADE ----------

    // Règles 1, 3 et 4 : formateur retiré des sessions planifiées futures et de ses formations,
    // puis INACTIVE ; sessions COMPLETED et CANCELLED inchangées ; entreprise INACTIVE
    @Test
    void deactivate_cascadesOnActiveTrainer() {
        givenTrainer(true, List.of(
                session(100L, "PLANNED", today.plusDays(10), today.plusDays(11)),
                session(101L, "COMPLETED", today.minusDays(20), today.minusDays(19)),
                session(102L, "CANCELLED", today.plusDays(5), today.plusDays(6))
        ), List.of(7L, 8L));

        companyService.setActive(COMPANY_ID, false);

        verify(trainingSessionService).removeTrainer(100L, TRAINER_ID);
        verify(trainingSessionService, never()).removeTrainer(eq(101L), anyLong());
        verify(trainingSessionService, never()).removeTrainer(eq(102L), anyLong());
        verify(trainingService).unassignTrainer(7L, TRAINER_ID);
        verify(trainingService).unassignTrainer(8L, TRAINER_ID);
        verify(statusHistoryService).changeTrainerStatus(TRAINER_ID, "INACTIVE");
        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "INACTIVE");
    }

    // Règle 5 : un formateur déjà inactif n'est pas touché
    @Test
    void deactivate_inactiveTrainer_isNotTouched() {
        givenTrainer(false, List.of(session(100L, "PLANNED", today.plusDays(10), today.plusDays(10))),
                List.of(7L));

        companyService.setActive(COMPANY_ID, false);

        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
        verify(trainingSessionService, never()).removeTrainer(anyLong(), anyLong());
        verify(trainingService, never()).unassignTrainer(anyLong(), anyLong());
        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "INACTIVE");
    }

    // Règle 6 : réactiver l'entreprise ne réactive pas ses formateurs
    @Test
    void activate_doesNotReactivateTrainers() {
        lenient().when(statusHistoryService.isCompanyActive(COMPANY_ID)).thenReturn(false);
        givenTrainer(false, List.of(), List.of());

        companyService.setActive(COMPANY_ID, true);

        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "ACTIVE");
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
    }

    // ---------- IDENTIFIANTS FISCAUX UNIQUES ----------

    private static final Long COUNTRY_ID = 5L;
    private static final Long NIF_TYPE_ID = 3L;

    // Le pays (Madagascar) et son type NIF (entités sans setters : on les mocke)
    private void givenCountryWithNif() {
        TaxIdType nif = mock(TaxIdType.class);
        lenient().when(nif.getId()).thenReturn(NIF_TYPE_ID);
        lenient().when(nif.getCode()).thenReturn("NIF");
        Country country = mock(Country.class);
        lenient().when(country.getName()).thenReturn("Madagascar");
        lenient().when(country.getTaxIdTypes()).thenReturn(List.of(nif));
        lenient().when(countryRepository.findById(COUNTRY_ID)).thenReturn(Optional.of(country));
    }

    // Formulaire avec un NIF saisi avec des espaces (comparé sans espaces et en majuscules)
    private CompanyRequest requestWithNif() {
        return new CompanyRequest("Mahajanga Tech Partners SARL", "contact@mahajanga-tech.mg", null, null,
                COUNTRY_ID, null, List.of(new CompanyTaxIdDto(NIF_TYPE_ID, " 9007 890123 ")));
    }

    // Création : un NIF déjà utilisé par une autre entreprise est refusé, sous le champ du NIF
    @Test
    void create_taxIdUsedByAnotherCompany_isRefused() {
        givenCountryWithNif();
        lenient().when(companyRepository.existsTaxIdUsedByAnotherCompany(NIF_TYPE_ID, "9007890123", null))
                .thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> companyService.create(requestWithNif()));

        assertEquals("taxId_" + NIF_TYPE_ID, error.getField());
        assertEquals("This NIF is already used by another company.", error.getMessage());
        verify(companyRepository, never()).save(any());
    }

    // Modification : un NIF déjà utilisé par une autre entreprise est refusé
    @Test
    void update_taxIdUsedByAnotherCompany_isRefused() {
        givenCountryWithNif();
        lenient().when(companyRepository.existsTaxIdUsedByAnotherCompany(NIF_TYPE_ID, "9007890123", COMPANY_ID))
                .thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> companyService.update(COMPANY_ID, requestWithNif()));

        assertEquals("taxId_" + NIF_TYPE_ID, error.getField());
        verify(auditService, never()).logUpdate(any(), any(), any(), any());
    }

    // Modification : l'entreprise garde son propre NIF (elle n'est pas comptée dans la recherche)
    @Test
    void update_companyKeepsItsOwnTaxId_isAccepted() {
        givenCountryWithNif();
        lenient().when(companyRepository.existsTaxIdUsedByAnotherCompany(NIF_TYPE_ID, "9007890123", COMPANY_ID))
                .thenReturn(false);

        companyService.update(COMPANY_ID, requestWithNif());

        // La recherche exclut bien l'entreprise modifiée (son id est transmis)
        verify(companyRepository).existsTaxIdUsedByAnotherCompany(NIF_TYPE_ID, "9007890123", COMPANY_ID);
        verify(auditService).logUpdate(any(), any(), any(), any());
    }

    // ---------- IMPACT ----------

    // L'impact liste le formateur actif, ses formations et ses sessions, avec celles qui bloquent
    @Test
    void getDeactivationImpact_listsTrainersAndBlockingSessions() {
        givenTrainer(true, List.of(
                session(100L, "PLANNED", today.plusDays(10), today.plusDays(10)),
                session(101L, "PLANNED", today.plusDays(1), today.plusDays(1))
        ), List.of(7L));
        TrainingListView training = mock(TrainingListView.class);
        lenient().when(training.getTitle()).thenReturn("Salesforce Flow Automation");
        lenient().when(trainingListViewRepository.findByIdInOrderByTitleAsc(List.of(7L))).thenReturn(List.of(training));

        CompanyDeactivationImpactDto impact = companyService.getDeactivationImpact(COMPANY_ID);

        assertTrue(impact.blocked());
        assertEquals(1, impact.trainers().size());
        TrainerImpact trainer = impact.trainers().get(0);
        assertEquals("Jean Randria", trainer.fullName());
        assertEquals(List.of("Salesforce Flow Automation"), trainer.trainingTitles());
        assertEquals(2, trainer.sessions().size());
        assertFalse(trainer.sessions().get(0).blocking());   // dans 10 jours
        assertTrue(trainer.sessions().get(1).blocking());    // demain
    }
}
