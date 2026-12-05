package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.exception.BusinessException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

// Quiz au format Excel (Apache POI) : lecture stricte d'un fichier importé, et modèle vide à télécharger.
// Format : 1re feuille ; ligne 1 = les 6 en-têtes ; une ligne par question ; lignes vides ignorées.
@Service
public class QuizExcelService {

    // Les 6 en-têtes attendus, dans cet ordre
    static final List<String> HEADERS =
            List.of("Question", "Answer A", "Answer B", "Answer C", "Answer D", "Correct answer");

    static final String FORMAT_MESSAGE = "The first row must contain exactly these 6 columns, in this order: "
            + "Question, Answer A, Answer B, Answer C, Answer D, Correct answer";
    static final String NOT_EXCEL_MESSAGE = "This file is not a valid Excel file (.xlsx)";

    // Mêmes limites que les questions existantes (QuestionData : 500 caractères par réponse)
    static final int MAX_ANSWER_LENGTH = 500;
    // Nombre maximum d'erreurs listées dans la réponse (le reste est compté)
    static final int MAX_LISTED_ERRORS = 50;

    private static final String LETTERS = "ABCD";
    // Un .xlsx est un fichier ZIP : il commence par "PK" + 3 + 4
    private static final byte[] ZIP_SIGNATURE = {0x50, 0x4B, 0x03, 0x04};

    private final int maxSizeMb;
    private final int maxQuestions;

    // Limites lues dans application.yaml (lms.quiz.import.max-size-mb et lms.quiz.max-questions)
    public QuizExcelService(@Value("${lms.quiz.import.max-size-mb}") int maxSizeMb,
                            @Value("${lms.quiz.max-questions}") int maxQuestions) {
        this.maxSizeMb = maxSizeMb;
        this.maxQuestions = maxQuestions;
    }

    // ---------- LECTURE D'UN FICHIER IMPORTÉ ----------

    // Les questions du fichier. Tout ou rien : s'il y a au moins une erreur, BusinessException (400)
    // avec la liste de TOUTES les erreurs (numéro de ligne Excel), et rien n'est renvoyé.
    public List<QuestionData> readQuestions(MultipartFile file) {
        checkFile(file);

        try (Workbook workbook = openWorkbook(file)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException(NOT_EXCEL_MESSAGE);
            }
            Sheet sheet = workbook.getSheetAt(0);   // seulement la première feuille
            DataFormatter formatter = new DataFormatter();
            formatter.setUseCachedValuesForFormulaCells(true);   // une formule : son dernier résultat

            // 1. Les en-têtes (sinon on ne lit pas la suite)
            checkHeaders(sheet.getRow(0), formatter);

            // 2. Une question par ligne ; toutes les erreurs sont notées
            List<String> errors = new ArrayList<>();
            List<QuestionData> questions = new ArrayList<>();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                List<String> cells = cellsOf(sheet.getRow(r), formatter);
                if (isEmpty(cells)) {
                    continue;   // ligne entièrement vide : ignorée
                }
                questions.add(readQuestion(cells, r + 1, errors));   // r + 1 = numéro de ligne dans Excel
            }

            // 3. Le nombre de questions (de 1 au maximum de la configuration)
            if (questions.isEmpty()) {
                throw new BusinessException("The file contains no question");
            }
            if (questions.size() > maxQuestions) {
                errors.add(0, "The file contains " + questions.size() + " questions: " + maxQuestions + " maximum");
            }

            // 4. Tout ou rien
            if (!errors.isEmpty()) {
                throw new BusinessException(summaryOf(errors.size()), limited(errors));
            }
            return questions;
        } catch (IOException e) {
            throw new IllegalStateException("Erreur lors de la lecture du fichier Excel", e);
        }
    }

    // Règle : un fichier choisi, pas trop gros, et qui est vraiment un fichier ZIP (comme tout .xlsx)
    private void checkFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please choose an Excel file (.xlsx)");
        }
        if (file.getSize() > maxSizeMb * 1024L * 1024L) {
            throw new BusinessException("The file is too large (" + maxSizeMb + " MB maximum)");
        }
        if (!hasZipSignature(file)) {
            throw new BusinessException(NOT_EXCEL_MESSAGE);
        }
    }

    // On ne fait pas confiance à l'extension : on lit les 4 premiers octets
    private boolean hasZipSignature(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] start = in.readNBytes(ZIP_SIGNATURE.length);
            if (start.length < ZIP_SIGNATURE.length) {
                return false;
            }
            for (int i = 0; i < ZIP_SIGNATURE.length; i++) {
                if (start[i] != ZIP_SIGNATURE[i]) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // Ouvre le classeur ; un ZIP qui n'est pas un classeur Excel (ou un .xls, un fichier protégé…) est refusé
    private Workbook openWorkbook(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return new XSSFWorkbook(in);
        } catch (Exception e) {
            throw new BusinessException(NOT_EXCEL_MESSAGE);
        }
    }

    // Règle : la 1re ligne contient exactement les 6 en-têtes, dans l'ordre (espaces et majuscules ignorés),
    // et rien après la 6e colonne
    private void checkHeaders(Row header, DataFormatter formatter) {
        if (header == null) {
            throw new BusinessException(FORMAT_MESSAGE);
        }
        for (int i = 0; i < HEADERS.size(); i++) {
            if (!textOf(header.getCell(i), formatter).equalsIgnoreCase(HEADERS.get(i))) {
                throw new BusinessException(FORMAT_MESSAGE);
            }
        }
        for (int i = HEADERS.size(); i < header.getLastCellNum(); i++) {
            if (!textOf(header.getCell(i), formatter).isEmpty()) {
                throw new BusinessException(FORMAT_MESSAGE);
            }
        }
    }

    // Une question : énoncé, 4 réponses remplies (500 caractères max), lettre A à D (majuscules et espaces ignorés)
    private QuestionData readQuestion(List<String> cells, int line, List<String> errors) {
        String statement = cells.get(0);
        if (statement.isEmpty()) {
            errors.add("Line " + line + ": the question is empty");
        }

        List<String> answers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String answer = cells.get(i + 1);
            String name = "Answer " + LETTERS.charAt(i);
            if (answer.isEmpty()) {
                errors.add("Line " + line + ": " + name + " is empty");
            } else if (answer.length() > MAX_ANSWER_LENGTH) {
                errors.add("Line " + line + ": " + name + " is longer than " + MAX_ANSWER_LENGTH + " characters");
            }
            answers.add(answer);
        }

        String letter = cells.get(5).toUpperCase();
        int correctIndex = letter.length() == 1 ? LETTERS.indexOf(letter) : -1;
        if (correctIndex < 0) {
            errors.add("Line " + line + ": the correct answer must be A, B, C or D");
        }
        return new QuestionData(statement, answers, correctIndex < 0 ? null : correctIndex);
    }

    // Les 6 premières cellules d'une ligne, en texte, sans espaces autour (les colonnes suivantes sont ignorées)
    private List<String> cellsOf(Row row, DataFormatter formatter) {
        List<String> cells = new ArrayList<>();
        for (int i = 0; i < HEADERS.size(); i++) {
            cells.add(row == null ? "" : textOf(row.getCell(i), formatter));
        }
        return cells;
    }

    // Texte d'une cellule tel qu'Excel l'affiche (un nombre 42 → "42"), sans espaces autour
    private String textOf(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private boolean isEmpty(List<String> cells) {
        for (String cell : cells) {
            if (!cell.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // Message général
    private String summaryOf(int errorCount) {
        return "The file contains " + errorCount + (errorCount == 1 ? " error" : " errors") + ". Nothing was imported.";
    }

    // Au plus 50 erreurs listées, puis "… and N more errors"
    private List<String> limited(List<String> errors) {
        if (errors.size() <= MAX_LISTED_ERRORS) {
            return errors;
        }
        List<String> result = new ArrayList<>(errors.subList(0, MAX_LISTED_ERRORS));
        result.add("… and " + (errors.size() - MAX_LISTED_ERRORS) + " more errors");
        return result;
    }

    // ---------- MODÈLE VIDE ----------

    // Le modèle à remplir : les 6 en-têtes (en gras, ligne figée) et une ligne d'exemple
    public byte[] buildTemplate() {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Quiz");

            // En-têtes en gras
            CellStyle headerStyle = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.size(); i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS.get(i));
                cell.setCellStyle(headerStyle);
            }

            // Ligne d'exemple
            List<String> example = List.of(
                    "What starts a record-triggered flow?",
                    "A record is created or updated",
                    "A user opens a report",
                    "A dashboard is refreshed",
                    "A page layout is changed",
                    "A");
            Row row = sheet.createRow(1);
            for (int i = 0; i < example.size(); i++) {
                row.createCell(i).setCellValue(example.get(i));
            }

            // Ligne des en-têtes figée, colonnes assez larges
            sheet.createFreezePane(0, 1);
            sheet.setColumnWidth(0, 60 * 256);
            for (int i = 1; i <= 4; i++) {
                sheet.setColumnWidth(i, 35 * 256);
            }
            sheet.setColumnWidth(5, 16 * 256);

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de créer le modèle Excel", e);
        }
    }
}
