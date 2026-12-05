package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.service.QuizExcelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Modèle Excel pour importer un quiz (adresse séparée : il n'est rattaché à aucune formation)
@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizTemplateController {

    private final QuizExcelService quizExcelService;

    // GET /api/quiz/import-template → le modèle .xlsx vide (6 en-têtes + une ligne d'exemple)
    @GetMapping("/import-template")
    public ResponseEntity<byte[]> importTemplate() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"quiz-import-template.xlsx\"")
                .body(quizExcelService.buildTemplate());
    }
}
