package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Tests de l'export Excel des formateurs, SANS base (le repository est mocké) :
// on relit le fichier produit avec Apache POI
@ExtendWith(MockitoExtension.class)
class TrainerExportServiceTest {

    @Mock private TrainerListViewRepository trainerListViewRepository;

    @InjectMocks private TrainerExportService trainerExportService;

    // Sans Spring, application.yaml n'est pas lu : on donne la même valeur que la configuration
    @BeforeEach
    void setUpCompanyName() {
        ReflectionTestUtils.setField(trainerExportService, "internalCompany", "Spoon Consulting");
    }

    // Une ligne de la vue v_trainer_list (l'entité n'a que des getters : on la mocke)
    private TrainerListView trainer(Long id, String lastName, String typeCode, String typeLabel,
                                    String companyName, boolean active, String salesforceId) {
        TrainerListView view = mock(TrainerListView.class);
        when(view.getId()).thenReturn(id);
        when(view.getLastName()).thenReturn(lastName);
        when(view.getFirstName()).thenReturn("Test");
        when(view.getEmail()).thenReturn(lastName.toLowerCase() + "@test.com");
        when(view.getPhone()).thenReturn(null);
        when(view.getTrainerTypeCode()).thenReturn(typeCode);
        when(view.getTrainerTypeLabel()).thenReturn(typeLabel);
        when(view.getCompanyName()).thenReturn(companyName);
        when(view.getCountryName()).thenReturn("Mauritius");
        when(view.getSpecialty()).thenReturn("Java");
        when(view.getActive()).thenReturn(active);
        when(view.getSalesforceEmployeeId()).thenReturn(salesforceId);
        when(view.getCreatedAt()).thenReturn(Instant.parse("2026-10-01T10:00:00Z"));
        return view;
    }

    // Ordre de l'écran respecté (ids reçus : 1 puis 2, la base les renvoie dans l'ordre inverse)
    @Test
    void export_internalAndExternalTrainers_followsIdsOrder() throws Exception {
        TrainerListView rabe = trainer(1L, "Rabe", "INTERNAL", "Internal", null, true, "005000000000001AAA");
        TrainerListView smith = trainer(2L, "Smith", "EXTERNAL", "External", "Tech Madagascar SARL", false, null);
        List<Long> ids = List.of(1L, 2L);
        when(trainerListViewRepository.findAllById(ids)).thenReturn(List.of(smith, rabe));

        byte[] bytes = trainerExportService.exportTrainers(ids);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Trainers", sheet.getSheetName());

            // Les 11 en-têtes, dans l'ordre
            List<String> expected = List.of("Last name", "First name", "Email", "Phone", "Type", "Company",
                    "Country", "Specialty", "Status", "Salesforce ID", "Created on");
            Row header = sheet.getRow(0);
            for (int i = 0; i < expected.size(); i++) {
                assertEquals(expected.get(i), header.getCell(i).getStringCellValue());
            }
            assertEquals(2, sheet.getLastRowNum());

            // Interne sans entreprise → Spoon Consulting ; date de création lue comme date
            Row internal = sheet.getRow(1);
            assertEquals("Spoon Consulting", internal.getCell(5).getStringCellValue());
            assertEquals("Active", internal.getCell(8).getStringCellValue());
            assertEquals("005000000000001AAA", internal.getCell(9).getStringCellValue());
            assertTrue(DateUtil.isCellDateFormatted(internal.getCell(10)));

            // Externe inactif → son entreprise, Inactive, pas de Salesforce ID
            Row external = sheet.getRow(2);
            assertEquals("Tech Madagascar SARL", external.getCell(5).getStringCellValue());
            assertEquals("Inactive", external.getCell(8).getStringCellValue());
            assertEquals("", external.getCell(9).getStringCellValue());
        }
    }
}
