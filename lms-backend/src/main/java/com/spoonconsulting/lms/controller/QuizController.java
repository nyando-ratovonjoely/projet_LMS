package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.quiz.QuizCreateRequest;
import com.spoonconsulting.lms.dto.quiz.QuizDto;
import com.spoonconsulting.lms.dto.quiz.QuizUpdateRequest;
import com.spoonconsulting.lms.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Le quiz est rattaché à une formation : /api/trainings/{trainingId}/quiz
@RestController
@RequestMapping("/api/trainings/{trainingId}/quiz")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;

    // GET → le quiz (ou NOT_GENERATED avec le nombre de questions et la durée prévus)
    @GetMapping
    public QuizDto get(@PathVariable Long trainingId) {
        return quizService.getByTraining(trainingId);
    }

    // POST .../generate → générer le quiz avec l'IA (une seule fois)
    // Corps facultatif { "numberOfQuestions": 8 } ; sans corps : le nombre calculé
    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public void generate(@PathVariable Long trainingId, @RequestBody(required = false) QuizCreateRequest request) {
        quizService.generate(trainingId, request == null ? null : request.numberOfQuestions());
    }

    // POST .../manual → créer le quiz à la main, sans l'IA (questions vides, à remplir dans la page de relecture)
    @PostMapping("/manual")
    @ResponseStatus(HttpStatus.CREATED)
    // Corps facultatif { "numberOfQuestions": 8 } ; sans corps : le nombre calculé
    public void createManually(@PathVariable Long trainingId,
                               @RequestBody(required = false) QuizCreateRequest request) {
        quizService.createManually(trainingId, request == null ? null : request.numberOfQuestions());
    }

    // POST .../import (multipart, champ "file") → importer un quiz existant depuis un fichier Excel (.xlsx)
    // Fichier absent : message clair du service (pas d'erreur 500)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public void importFromExcel(@PathVariable Long trainingId,
                                @RequestParam(value = "file", required = false) MultipartFile file) {
        quizService.importFromExcel(trainingId, file);
    }

    // PUT → corrections de l'admin (quiz non validé)
    @PutMapping
    public void update(@PathVariable Long trainingId, @Valid @RequestBody QuizUpdateRequest request) {
        quizService.update(trainingId, request);
    }

    // PATCH .../validate → valider le quiz (définitif)
    @PatchMapping("/validate")
    public void validate(@PathVariable Long trainingId) {
        quizService.validate(trainingId);
    }
}