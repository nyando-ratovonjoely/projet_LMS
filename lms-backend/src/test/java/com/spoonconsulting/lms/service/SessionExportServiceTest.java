package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Tests de l'export Excel des sessions, SANS base (le repository est mocké) :
// on relit le fichier produit avec Apache POI
@ExtendWith(MockitoExtension.class)
class SessionExportServiceTest {

    private static final LocalDate START = LocalDate.of(2026, 11, 20);

    @Mock private SessionListViewRepository sessionListViewRepository;

    @InjectMocks private SessionExportService sessionExportService;

    // Une ligne de la vue v_session_list (l'entité n'a que des getters : on la mocke)
    private SessionListView session(Long id, String title, String trainers, String statusLabel) {
        SessionListView view = mock(SessionListView.class);
        when(view.getId()).thenReturn(id);
        when(view.getTrainingTitle()).thenReturn(title);
        when(view.getStartDate()).thenReturn(START);
        when(view.getEndDate()).thenReturn(START.plusDays(2));
        when(view.getDeliveryModeLabel()).thenReturn("Virtual");
        when(view.getCountryName()).thenReturn(null);
        when(view.getRoomName()).thenReturn(null);
        when(view.getMeetingLink()).thenReturn("https://meet.example.com/abc");
        when(view.getTrainerNames()).thenReturn(trainers);
        when(view.getMaxParticipants()).thenReturn(12);
        when(view.getStatusLabel()).thenReturn(statusLabel);
        return view;
    }

    // Ordre de l'écran respecté, id inconnu ignoré, session annulée exportée (plus de filtre de statut)
    @Test
    void export_followsIdsOrder_andIgnoresUnknownIds() throws Exception {
        SessionListView java = session(1L, "Java Basics", "Aina Rakoto|Lova Randria", "Planned");
        SessionListView salesforce = session(2L, "Salesforce Admin", null, "Cancelled");
        // Ids reçus : 2 puis 1 (99 n'existe pas) ; la base les renvoie dans un autre ordre
        List<Long> ids = List.of(2L, 99L, 1L);
        when(sessionListViewRepository.findAllById(ids)).thenReturn(List.of(java, salesforce));

        byte[] bytes = sessionExportService.exportSessions(ids);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Sessions", sheet.getSheetName());

            // Les 10 en-têtes, dans l'ordre
            List<String> expected = List.of("Training", "Start date", "End date", "Delivery mode", "Country",
                    "Room", "Meeting link", "Trainers", "Seats", "Status");
            Row header = sheet.getRow(0);
            for (int i = 0; i < expected.size(); i++) {
                assertEquals(expected.get(i), header.getCell(i).getStringCellValue());
            }

            // 2 lignes, dans l'ordre des ids : d'abord la session 2 (annulée), puis la 1
            assertEquals(2, sheet.getLastRowNum());
            Row first = sheet.getRow(1);
            assertEquals("Salesforce Admin", first.getCell(0).getStringCellValue());
            assertEquals("Cancelled", first.getCell(9).getStringCellValue());

            Row second = sheet.getRow(2);
            assertEquals("Java Basics", second.getCell(0).getStringCellValue());
            assertTrue(DateUtil.isCellDateFormatted(second.getCell(1)));               // vraie date
            assertEquals(START, second.getCell(1).getLocalDateTimeCellValue().toLocalDate());
            assertEquals("Aina Rakoto, Lova Randria", second.getCell(7).getStringCellValue());
            assertEquals(CellType.NUMERIC, second.getCell(8).getCellType());            // places en nombre
            assertEquals(12, second.getCell(8).getNumericCellValue());
            assertEquals("Planned", second.getCell(9).getStringCellValue());
        }
    }

    // Liste vide → seulement la ligne d'en-têtes, sans erreur
    @Test
    void export_noId_writesOnlyHeader() throws Exception {
        when(sessionListViewRepository.findAllById(List.of())).thenReturn(List.of());

        byte[] bytes = sessionExportService.exportSessions(List.of());

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals(0, sheet.getLastRowNum());
            assertEquals("Training", sheet.getRow(0).getCell(0).getStringCellValue());
        }
    }
}
