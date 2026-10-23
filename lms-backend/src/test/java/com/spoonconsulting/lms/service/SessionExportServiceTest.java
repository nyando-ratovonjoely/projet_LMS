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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests de l'export Excel des sessions, SANS base (le repository est mocké) :
// on relit le fichier produit avec Apache POI
@ExtendWith(MockitoExtension.class)
class SessionExportServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 23);
    private static final List<String> UPCOMING_STATUSES = List.of("PLANNED", "IN_PROGRESS");

    @Mock private SessionListViewRepository sessionListViewRepository;

    @InjectMocks private SessionExportService sessionExportService;

    // Une ligne de la vue v_session_list (l'entité n'a que des getters : on la mocke)
    private SessionListView session(String title, LocalDate start, String trainers, String statusLabel) {
        SessionListView view = mock(SessionListView.class);
        when(view.getTrainingTitle()).thenReturn(title);
        when(view.getStartDate()).thenReturn(start);
        when(view.getEndDate()).thenReturn(start.plusDays(2));
        when(view.getDeliveryModeLabel()).thenReturn("Virtual");
        when(view.getCountryName()).thenReturn(null);
        when(view.getRoomName()).thenReturn(null);
        when(view.getMeetingLink()).thenReturn("https://meet.example.com/abc");
        when(view.getTrainerNames()).thenReturn(trainers);
        when(view.getMaxParticipants()).thenReturn(12);
        when(view.getStatusLabel()).thenReturn(statusLabel);
        return view;
    }

    @Test
    void export_twoSessions_writesHeaderAndTwoRows() throws Exception {
        List<SessionListView> sessions = List.of(
                session("Java Basics", TODAY.plusDays(5), "Aina Rakoto|Lova Randria", "Planned"),
                session("Salesforce Admin", TODAY.plusDays(10), null, "In progress"));
        when(sessionListViewRepository
                .findByStatusCodeInAndEndDateGreaterThanEqualOrderByStartDateAscTrainingTitleAsc(UPCOMING_STATUSES, TODAY))
                .thenReturn(sessions);

        byte[] bytes = sessionExportService.exportUpcomingSessions(TODAY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Upcoming sessions", sheet.getSheetName());

            // Les 10 en-têtes, dans l'ordre
            List<String> expected = List.of("Training", "Start date", "End date", "Delivery mode", "Country",
                    "Room", "Meeting link", "Trainers", "Seats", "Status");
            Row header = sheet.getRow(0);
            for (int i = 0; i < expected.size(); i++) {
                assertEquals(expected.get(i), header.getCell(i).getStringCellValue());
            }

            // 2 lignes de données
            assertEquals(2, sheet.getLastRowNum());

            Row first = sheet.getRow(1);
            assertEquals("Java Basics", first.getCell(0).getStringCellValue());
            assertTrue(DateUtil.isCellDateFormatted(first.getCell(1)));               // vraie date
            assertEquals(TODAY.plusDays(5), first.getCell(1).getLocalDateTimeCellValue().toLocalDate());
            assertEquals("Aina Rakoto, Lova Randria", first.getCell(7).getStringCellValue());
            assertEquals(CellType.NUMERIC, first.getCell(8).getCellType());             // places en nombre
            assertEquals(12, first.getCell(8).getNumericCellValue());
            assertEquals("Planned", first.getCell(9).getStringCellValue());

            assertEquals("In progress", sheet.getRow(2).getCell(9).getStringCellValue());
        }
    }

    @Test
    void export_noSession_writesOnlyHeader() throws Exception {
        when(sessionListViewRepository
                .findByStatusCodeInAndEndDateGreaterThanEqualOrderByStartDateAscTrainingTitleAsc(UPCOMING_STATUSES, TODAY))
                .thenReturn(List.of());

        byte[] bytes = sessionExportService.exportUpcomingSessions(TODAY);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals(0, sheet.getLastRowNum());                 // seulement la ligne d'en-têtes
            assertEquals("Training", sheet.getRow(0).getCell(0).getStringCellValue());
        }

        // Le repository est appelé avec la date donnée (et les statuts des sessions à venir)
        verify(sessionListViewRepository)
                .findByStatusCodeInAndEndDateGreaterThanEqualOrderByStartDateAscTrainingTitleAsc(UPCOMING_STATUSES, TODAY);
    }
}
