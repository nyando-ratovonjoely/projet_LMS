package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.quiz.QuestionData;
import com.spoonconsulting.lms.exception.BusinessException;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Tests de la lecture stricte d'un quiz Excel (fichiers construits en mémoire avec POI, sans base)
class QuizExcelServiceTest {

    // Mêmes limites que la configuration (lms.quiz.import.*)
    private final QuizExcelService service = new QuizExcelService(2, 100);

    private static final List<Object> HEADER =
            List.of("Question", "Answer A", "Answer B", "Answer C", "Answer D", "Correct answer");

    // Une ligne de question complète
    private static List<Object> question(String statement, String letter) {
        return List.of(statement, "Answer one", "Answer two", "Answer three", "Answer four", letter);
    }

    // Un vrai fichier .xlsx avec ces lignes (une liste vide = ligne vide)
    private static MockMultipartFile excel(List<List<Object>> rows) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Quiz");
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < rows.get(r).size(); c++) {
                    Object value = rows.get(r).get(c);
                    if (value instanceof Number number) {
                        row.createCell(c).setCellValue(number.doubleValue());
                    } else {
                        row.createCell(c).setCellValue((String) value);
                    }
                }
            }
            workbook.write(out);
            return new MockMultipartFile("file", "quiz.xlsx", "application/octet-stream", out.toByteArray());
        }
    }

    // En-têtes + ces lignes
    private static MockMultipartFile excelWithHeader(List<List<Object>> questions) throws IOException {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(HEADER);
        rows.addAll(questions);
        return excel(rows);
    }

    // ---------- FICHIER VALIDE ----------

    @Test
    void validFile_returnsQuestionsWithCorrectIndex() throws IOException {
        List<QuestionData> questions = service.readQuestions(excelWithHeader(List.of(
                question("What is a flow?", "B"),
                question("What is a report?", "D"))));

        assertEquals(2, questions.size());
        assertEquals("What is a flow?", questions.get(0).statement());
        assertEquals(List.of("Answer one", "Answer two", "Answer three", "Answer four"), questions.get(0).answers());
        assertEquals(1, questions.get(0).correctIndex());
        assertEquals(3, questions.get(1).correctIndex());
    }

    // Lignes entièrement vides ignorées ; lettre en minuscules avec des espaces acceptée ; nombre lu comme texte
    @Test
    void emptyRowsIgnored_lowercaseLetterAndNumbersAccepted() throws IOException {
        List<QuestionData> questions = service.readQuestions(excelWithHeader(List.of(
                question("Question 1", " c "),
                List.of(),
                List.of("", "", "", "", "", ""),
                List.of("How many days?", 1, 2, 3, 42, "d"))));

        assertEquals(2, questions.size());
        assertEquals(2, questions.get(0).correctIndex());
        assertEquals("42", questions.get(1).answers().get(3));
        assertEquals(3, questions.get(1).correctIndex());
    }

    // ---------- ERREURS (tout ou rien) ----------

    // Plusieurs erreurs listées en une fois, avec le numéro de ligne Excel
    @Test
    void severalErrors_areAllListedWithTheirLineNumber() throws IOException {
        BusinessException error = assertThrows(BusinessException.class, () -> service.readQuestions(excelWithHeader(List.of(
                List.of("", "a", "b", "c", "d", "A"),                       // ligne 2 : énoncé vide
                List.of("Question 3", "a", "b", "", "d", "A"),              // ligne 3 : réponse C vide
                question("Question 4", "E"),                                // ligne 4 : lettre invalide
                question("Question 5", "A")))));                            // ligne 5 : correcte

        assertEquals("The file contains 3 errors. Nothing was imported.", error.getMessage());
        assertEquals(List.of(
                "Line 2: the question is empty",
                "Line 3: Answer C is empty",
                "Line 4: the correct answer must be A, B, C or D"), error.getDetails());
    }

    // Une réponse de plus de 500 caractères (même limite que les questions existantes)
    @Test
    void answerTooLong_isRefused() throws IOException {
        String tooLong = "x".repeat(501);
        BusinessException error = assertThrows(BusinessException.class, () -> service.readQuestions(excelWithHeader(List.of(
                List.of("Question", "a", tooLong, "c", "d", "A")))));

        assertEquals(List.of("Line 2: Answer B is longer than 500 characters"), error.getDetails());
    }

    // Lettre absente ou de plusieurs caractères
    @Test
    void missingOrLongLetter_isRefused() throws IOException {
        BusinessException error = assertThrows(BusinessException.class, () -> service.readQuestions(excelWithHeader(List.of(
                question("Question 1", ""),
                question("Question 2", "AB")))));

        assertEquals(2, error.getDetails().size());
    }

    // Mauvais en-têtes (ordre ou texte) : refus avec le format attendu, sans lire la suite
    @Test
    void wrongHeaders_areRefusedWithTheExpectedFormat() throws IOException {
        MockMultipartFile file = excel(List.of(
                List.of("Question", "Answer B", "Answer A", "Answer C", "Answer D", "Correct answer"),
                question("Question 1", "A")));

        BusinessException error = assertThrows(BusinessException.class, () -> service.readQuestions(file));

        assertEquals(QuizExcelService.FORMAT_MESSAGE, error.getMessage());
        assertNull(error.getDetails());
    }

    // Une 7e colonne d'en-tête remplie : refus ; en-têtes en minuscules : acceptés
    @Test
    void extraHeaderColumn_isRefused_butHeaderCaseIsIgnored() throws IOException {
        MockMultipartFile extra = excel(List.of(
                List.of("Question", "Answer A", "Answer B", "Answer C", "Answer D", "Correct answer", "Comment"),
                question("Question 1", "A")));
        MockMultipartFile lowercase = excel(List.of(
                List.of("question", "answer a", "answer b", "answer c", "answer d", " correct answer "),
                question("Question 1", "A")));

        assertThrows(BusinessException.class, () -> service.readQuestions(extra));
        assertEquals(1, service.readQuestions(lowercase).size());
    }

    // Seulement les en-têtes : aucune question
    @Test
    void noQuestion_isRefused() throws IOException {
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.readQuestions(excelWithHeader(List.of())));

        assertEquals("The file contains no question", error.getMessage());
    }

    // Plus de 100 questions : refus (le nombre est rappelé en premier)
    @Test
    void moreThan100Questions_isRefused() throws IOException {
        List<List<Object>> questions = new ArrayList<>();
        for (int i = 1; i <= 101; i++) {
            questions.add(question("Question " + i, "A"));
        }

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.readQuestions(excelWithHeader(questions)));

        assertEquals("The file contains 101 questions: 100 maximum", error.getDetails().get(0));
    }

    // Au plus 50 erreurs listées, puis le nombre restant
    @Test
    void manyErrors_areLimitedTo50() throws IOException {
        List<List<Object>> questions = new ArrayList<>();
        for (int i = 1; i <= 60; i++) {
            questions.add(question("", "A"));   // 60 énoncés vides
        }

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.readQuestions(excelWithHeader(questions)));

        assertEquals("The file contains 60 errors. Nothing was imported.", error.getMessage());
        assertEquals(51, error.getDetails().size());
        assertEquals("… and 10 more errors", error.getDetails().get(50));
    }

    // ---------- FAUX FICHIERS ----------

    // Un texte renommé en .xlsx, un ZIP qui n'est pas un classeur : refusés (on ne croit pas l'extension)
    @Test
    void fakeExcelFiles_areRefused() throws IOException {
        MockMultipartFile text = new MockMultipartFile("file", "quiz.xlsx", "application/octet-stream",
                "Question;Answer A".getBytes());

        ByteArrayOutputStream zipBytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
            zip.putNextEntry(new ZipEntry("hello.txt"));
            zip.write("not a workbook".getBytes());
            zip.closeEntry();
        }
        MockMultipartFile zip = new MockMultipartFile("file", "quiz.xlsx", "application/octet-stream",
                zipBytes.toByteArray());

        assertEquals(QuizExcelService.NOT_EXCEL_MESSAGE,
                assertThrows(BusinessException.class, () -> service.readQuestions(text)).getMessage());
        assertEquals(QuizExcelService.NOT_EXCEL_MESSAGE,
                assertThrows(BusinessException.class, () -> service.readQuestions(zip)).getMessage());
    }

    // Fichier absent ou trop gros (plus de 2 Mo)
    @Test
    void missingOrTooLargeFile_isRefused() {
        byte[] big = new byte[3 * 1024 * 1024];
        big[0] = 0x50;
        big[1] = 0x4B;
        MockMultipartFile tooLarge = new MockMultipartFile("file", "quiz.xlsx", "application/octet-stream", big);

        assertThrows(BusinessException.class, () -> service.readQuestions(null));
        assertEquals("The file is too large (2 MB maximum)",
                assertThrows(BusinessException.class, () -> service.readQuestions(tooLarge)).getMessage());
    }

    // ---------- MODÈLE ----------

    // Le modèle : 6 en-têtes en gras, ligne figée, une ligne d'exemple… et il est lui-même importable
    @Test
    void template_hasBoldFrozenHeadersAndAValidExample() throws IOException {
        byte[] template = service.buildTemplate();

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(template))) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(0);
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                headers.add(header.getCell(i).getStringCellValue());
            }
            assertEquals(Arrays.asList("Question", "Answer A", "Answer B", "Answer C", "Answer D", "Correct answer"),
                    headers);
            assertTrue(workbook.getFontAt(header.getCell(0).getCellStyle().getFontIndex()).getBold());
            assertTrue(sheet.getPaneInformation().isFreezePane());
        }
        MockMultipartFile file = new MockMultipartFile("file", "template.xlsx", "application/octet-stream", template);
        assertEquals(1, service.readQuestions(file).size());
    }
}
