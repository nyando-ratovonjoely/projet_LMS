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
import com.spoonconsulting.lms.repository.TrainerRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.TrainingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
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

// Tests unitaires de CompanyService, SANS base de données (mocks Mockito) :
// désactivation en cascade (les règles des sessions sont testées dans TrainerServiceTest)
// et identifiants fiscaux uniques
@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock private CompanyListViewRepository companyListViewRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private CountryRepository countryRepository;
    @Mock private AuditService auditService;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingRepository trainingRepository;
    @Mock private TrainingListViewRepository trainingListViewRepository;
    @Mock private TrainerService trainerService;

    @InjectMocks private CompanyService companyService;

    private static final Long COMPANY_ID = 1L;
    private static final Long TRAINER_ID = 10L;
    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        Company company = new Company();
        company.setId(COMPANY_ID);
        company.setName("Mahajanga Tech Partners SARL");
        lenient().when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(company));
        lenient().when(statusHistoryService.isCompanyActive(COMPANY_ID)).thenReturn(true);
        lenient().when(trainerService.getNoticeDays()).thenReturn(2);
    }

    // ---------- PRÉPARATION ----------

    // L'entreprise a un formateur (actif ou non) ; leadsSoon = il anime une session bloquante
    private void givenTrainer(boolean active, boolean leadsSoon) {
        Trainer trainer = new Trainer();
        trainer.setId(TRAINER_ID);
        trainer.setFirstName("Jean");
        trainer.setLastName("Randria");
        lenient().when(trainerRepository.findByCompanyId(COMPANY_ID)).thenReturn(List.of(trainer));
        lenient().when(statusHistoryService.isTrainerActive(TRAINER_ID)).thenReturn(active);
        lenient().when(trainerService.leadsSessionSoon(eq(TRAINER_ID), any())).thenReturn(leadsSoon);
    }

    // ---------- DÉSACTIVATION EN CASCADE ----------

    // Règle 2 : un formateur qui anime une session bientôt bloque toute la désactivation
    @Test
    void deactivate_trainerLeadsSessionSoon_isRefused() {
        givenTrainer(true, true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> companyService.setActive(COMPANY_ID, false));

        assertTrue(error.getMessage().startsWith("This company cannot be deactivated"));
        verify(trainerService, never()).deactivateAndUnassign(anyLong(), any());
        verify(statusHistoryService, never()).changeCompanyStatus(anyLong(), anyString());
    }

    // Règles 1 et 3 : chaque formateur actif est désactivé et retiré (TrainerService), puis l'entreprise
    @Test
    void deactivate_cascadesOnActiveTrainer() {
        givenTrainer(true, false);

        companyService.setActive(COMPANY_ID, false);

        verify(trainerService).deactivateAndUnassign(TRAINER_ID, today);
        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "INACTIVE");
    }

    // Règle 5 : un formateur déjà inactif n'est pas touché
    @Test
    void deactivate_inactiveTrainer_isNotTouched() {
        givenTrainer(false, false);

        companyService.setActive(COMPANY_ID, false);

        verify(trainerService, never()).deactivateAndUnassign(anyLong(), any());
        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "INACTIVE");
    }

    // Règle 6 : réactiver l'entreprise ne réactive pas ses formateurs
    @Test
    void activate_doesNotReactivateTrainers() {
        lenient().when(statusHistoryService.isCompanyActive(COMPANY_ID)).thenReturn(false);
        givenTrainer(false, false);

        companyService.setActive(COMPANY_ID, true);

        verify(statusHistoryService).changeCompanyStatus(COMPANY_ID, "ACTIVE");
        verify(statusHistoryService, never()).changeTrainerStatus(anyLong(), anyString());
        verify(trainerService, never()).setActive(anyLong(), eq(true));
    }

    // L'impact liste le formateur actif, ses formations et ses sessions, avec celles qui bloquent
    @Test
    void getDeactivationImpact_listsTrainersAndBlockingSessions() {
        givenTrainer(true, true);
        SessionListView later = mock(SessionListView.class);
        SessionListView tomorrow = mock(SessionListView.class);
        lenient().when(trainerService.plannedOrInProgressSessions(TRAINER_ID)).thenReturn(List.of(later, tomorrow));
        lenient().when(trainerService.isBlocking(later, today)).thenReturn(false);
        lenient().when(trainerService.isBlocking(tomorrow, today)).thenReturn(true);

        TrainingListView training = mock(TrainingListView.class);
        lenient().when(training.getTitle()).thenReturn("Salesforce Flow Automation");
        lenient().when(trainingRepository.findIdsByTrainerId(TRAINER_ID)).thenReturn(List.of(7L));
        lenient().when(trainingListViewRepository.findByIdInOrderByTitleAsc(List.of(7L))).thenReturn(List.of(training));

        CompanyDeactivationImpactDto impact = companyService.getDeactivationImpact(COMPANY_ID);

        assertTrue(impact.blocked());
        TrainerImpact trainer = impact.trainers().get(0);
        assertEquals("Jean Randria", trainer.fullName());
        assertEquals(List.of("Salesforce Flow Automation"), trainer.trainingTitles());
        assertFalse(trainer.sessions().get(0).blocking());
        assertTrue(trainer.sessions().get(1).blocking());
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
}
