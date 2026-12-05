package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Export Excel (.xlsx) des sessions affichées dans la liste, construit avec Apache POI
@Service
@RequiredArgsConstructor
public class SessionExportService {

    // En-têtes du fichier, dans l'ordre des colonnes
    private static final String[] HEADERS = {
            "Training", "Start date", "End date", "Delivery mode", "Country",
            "Room", "Meeting link", "Trainers", "Seats", "Status"
    };

    // Colonne du lien de réunion et sa largeur maximale (en 1/256 de caractère)
    private static final int MEETING_LINK_COLUMN = 6;
    private static final int MAX_LINK_WIDTH = 50 * 256;

    private final SessionListViewRepository sessionListViewRepository;

    // Exactement les sessions affichées dans la liste : la page envoie leurs ids (déjà filtrés
    // et triés), on relit les lignes dans la vue et on garde l'ordre de l'écran
    @Transactional(readOnly = true)
    public byte[] exportSessions(List<Long> ids) {
        List<SessionListView> sessions = inIdsOrder(ids, sessionListViewRepository.findAllById(ids));

        // try-with-resources : le classeur est toujours fermé, même en cas d'erreur
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Sessions");
            CellStyle dateStyle = createDateStyle(workbook);

            writeHeader(sheet, createHeaderStyle(workbook));
            int rowIndex = 1;
            for (SessionListView session : sessions) {
                writeSession(sheet.createRow(rowIndex), session, dateStyle);
                rowIndex++;
            }
            adjustColumns(sheet);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer le fichier Excel des sessions", e);
        }
    }

    // Remet les lignes dans l'ordre des ids reçus (findAllById ne garantit pas l'ordre) ;
    // un id inconnu est simplement ignoré
    private List<SessionListView> inIdsOrder(List<Long> ids, List<SessionListView> rows) {
        Map<Long, SessionListView> byId = new HashMap<>();
        for (SessionListView row : rows) {
            byId.put(row.getId(), row);
        }
        List<SessionListView> ordered = new ArrayList<>();
        for (Long id : ids) {
            if (byId.containsKey(id)) {
                ordered.add(byId.get(id));
            }
        }
        return ordered;
    }

    // Ligne d'en-têtes : en gras, figée en haut, avec les filtres Excel
    private void writeHeader(Sheet sheet, CellStyle headerStyle) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(headerStyle);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, 0, 0, HEADERS.length - 1));
    }

    // Une ligne = une session (dates en vraies dates, places en nombre)
    private void writeSession(Row row, SessionListView session, CellStyle dateStyle) {
        row.createCell(0).setCellValue(session.getTrainingTitle());
        writeDate(row.createCell(1), session.getStartDate(), dateStyle);
        writeDate(row.createCell(2), session.getEndDate(), dateStyle);
        row.createCell(3).setCellValue(session.getDeliveryModeLabel());
        row.createCell(4).setCellValue(textOrEmpty(session.getCountryName()));
        row.createCell(5).setCellValue(textOrEmpty(session.getRoomName()));
        row.createCell(6).setCellValue(textOrEmpty(session.getMeetingLink()));
        // Dans la vue, les noms sont séparés par "|" : on les sépare par ", " dans le fichier
        row.createCell(7).setCellValue(textOrEmpty(session.getTrainerNames()).replace("|", ", "));
        if (session.getMaxParticipants() != null) {
            row.createCell(8).setCellValue(session.getMaxParticipants());
        }
        row.createCell(9).setCellValue(session.getStatusLabel());
    }

    // Écrit une date (cellule laissée vide si la date est absente)
    private void writeDate(Cell cell, LocalDate date, CellStyle dateStyle) {
        if (date != null) {
            cell.setCellValue(date);
            cell.setCellStyle(dateStyle);
        }
    }

    // Une valeur absente devient une cellule vide
    private String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    // Largeur des colonnes selon leur contenu (le lien de réunion est limité)
    private void adjustColumns(Sheet sheet) {
        for (int i = 0; i < HEADERS.length; i++) {
            sheet.autoSizeColumn(i);
        }
        if (sheet.getColumnWidth(MEETING_LINK_COLUMN) > MAX_LINK_WIDTH) {
            sheet.setColumnWidth(MEETING_LINK_COLUMN, MAX_LINK_WIDTH);
        }
    }

    // Style des en-têtes : gras, fond gris clair
    private CellStyle createHeaderStyle(Workbook workbook) {
        Font bold = workbook.createFont();
        bold.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(bold);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    // Style des dates : format jour/mois/année
    private CellStyle createDateStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
        return style;
    }
}
