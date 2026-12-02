package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.entity.view.TrainerListView;
import com.spoonconsulting.lms.repository.TrainerListViewRepository;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Export Excel (.xlsx) des formateurs affichés dans la liste, construit avec Apache POI
// (même modèle que SessionExportService)
@Service
@RequiredArgsConstructor
public class TrainerExportService {

    // En-têtes du fichier, dans l'ordre des colonnes
    private static final String[] HEADERS = {
            "Last name", "First name", "Email", "Phone", "Type", "Company",
            "Country", "Specialty", "Status", "Salesforce ID", "Created on"
    };

    // Un formateur interne n'a pas d'entreprise partenaire : il travaille chez nous
    // (nom de l'entreprise lu dans application.yaml : lms.company-name)
    @Value("${lms.company-name}")
    private String internalCompany;

    private final TrainerListViewRepository trainerListViewRepository;

    // Exactement les formateurs affichés dans la liste : la page envoie leurs ids (déjà filtrés
    // et triés), on relit les lignes dans la vue et on garde l'ordre de l'écran
    @Transactional(readOnly = true)
    public byte[] exportTrainers(List<Long> ids) {
        List<TrainerListView> trainers = inIdsOrder(ids, trainerListViewRepository.findAllById(ids));

        // try-with-resources : le classeur est toujours fermé, même en cas d'erreur
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Trainers");
            CellStyle dateStyle = createDateStyle(workbook);

            writeHeader(sheet, createHeaderStyle(workbook));
            int rowIndex = 1;
            for (TrainerListView trainer : trainers) {
                writeTrainer(sheet.createRow(rowIndex), trainer, dateStyle);
                rowIndex++;
            }
            adjustColumns(sheet);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer le fichier Excel des formateurs", e);
        }
    }

    // Remet les lignes dans l'ordre des ids reçus (findAllById ne garantit pas l'ordre) ;
    // un id inconnu est simplement ignoré
    private List<TrainerListView> inIdsOrder(List<Long> ids, List<TrainerListView> rows) {
        Map<Long, TrainerListView> byId = new HashMap<>();
        for (TrainerListView row : rows) {
            byId.put(row.getId(), row);
        }
        List<TrainerListView> ordered = new ArrayList<>();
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

    // Une ligne = un formateur
    private void writeTrainer(Row row, TrainerListView trainer, CellStyle dateStyle) {
        row.createCell(0).setCellValue(trainer.getLastName());
        row.createCell(1).setCellValue(trainer.getFirstName());
        row.createCell(2).setCellValue(trainer.getEmail());
        row.createCell(3).setCellValue(textOrEmpty(trainer.getPhone()));
        row.createCell(4).setCellValue(trainer.getTrainerTypeLabel());
        row.createCell(5).setCellValue(companyOf(trainer));
        row.createCell(6).setCellValue(textOrEmpty(trainer.getCountryName()));
        row.createCell(7).setCellValue(trainer.getSpecialty());
        row.createCell(8).setCellValue(Boolean.TRUE.equals(trainer.getActive()) ? "Active" : "Inactive");
        row.createCell(9).setCellValue(textOrEmpty(trainer.getSalesforceEmployeeId()));
        writeDate(row.createCell(10), trainer.getCreatedAt(), dateStyle);
    }

    // Entreprise affichée : celle de l'externe, ou Spoon Consulting pour un interne (comme dans la liste)
    private String companyOf(TrainerListView trainer) {
        if ("INTERNAL".equals(trainer.getTrainerTypeCode()) && trainer.getCompanyName() == null) {
            return internalCompany;
        }
        return textOrEmpty(trainer.getCompanyName());
    }

    // Écrit une date (jour local du serveur) ; cellule laissée vide si la date est absente
    private void writeDate(Cell cell, Instant instant, CellStyle dateStyle) {
        if (instant != null) {
            cell.setCellValue(LocalDate.ofInstant(instant, ZoneId.systemDefault()));
            cell.setCellStyle(dateStyle);
        }
    }

    // Une valeur absente devient une cellule vide
    private String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    // Largeur des colonnes selon leur contenu
    private void adjustColumns(Sheet sheet) {
        for (int i = 0; i < HEADERS.length; i++) {
            sheet.autoSizeColumn(i);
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
