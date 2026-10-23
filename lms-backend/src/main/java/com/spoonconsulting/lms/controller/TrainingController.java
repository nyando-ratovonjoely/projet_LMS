package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.training.TrainingDetailDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;
import com.spoonconsulting.lms.dto.training.TrainingRequest;
import com.spoonconsulting.lms.service.TrainingPdfService;
import com.spoonconsulting.lms.service.TrainingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trainings")
@RequiredArgsConstructor
public class TrainingController {

    private final TrainingService trainingService;
    private final TrainingPdfService trainingPdfService;

    // POST /api/trainings → créer une formation (renvoie son id)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody TrainingRequest request) {
        return trainingService.create(request);
    }

        // GET /api/trainings → catalogue des formations
    @GetMapping
    public List<TrainingListDto> getAll() {
        return trainingService.getAll();
    }

    // GET /api/trainings/5/export/pdf → fiche PDF de la formation 5
    @GetMapping("/{id}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] file = trainingPdfService.exportTraining(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"training-" + id + ".pdf\"")
                .body(file);
    }

    // PATCH /api/trainings/5/publish → publier la formation 5
    @PatchMapping("/{id}/publish")
    public void publish(@PathVariable Long id) {
        trainingService.publish(id);
    }

    // PATCH /api/trainings/5/archive → archiver la formation 5
    @PatchMapping("/{id}/archive")
    public void archive(@PathVariable Long id) {
        trainingService.archive(id);
    }

    // POST /api/trainings/5/duplicate → dupliquer la formation 5 (renvoie l'id de la copie)
    @PostMapping("/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public Long duplicate(@PathVariable Long id) {
        return trainingService.duplicate(id);
    }

    // GET /api/trainings/5 → détail complet de la formation 5
    @GetMapping("/{id}")
    public TrainingDetailDto getById(@PathVariable Long id) {
        return trainingService.getById(id);
    }

    // PUT /api/trainings/5 → modifier la formation 5
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @Valid @RequestBody TrainingRequest request) {
        trainingService.update(id, request);
    }

        // POST /api/trainings/5/trainers/3 → affecter le formateur 3 à la formation 5
    @PostMapping("/{id}/trainers/{trainerId}")
    public void assignTrainer(@PathVariable Long id, @PathVariable Long trainerId) {
        trainingService.assignTrainer(id, trainerId);
    }

    // DELETE /api/trainings/5/trainers/3 → retirer le formateur 3 de la formation 5
    @DeleteMapping("/{id}/trainers/{trainerId}")
    public void unassignTrainer(@PathVariable Long id, @PathVariable Long trainerId) {
        trainingService.unassignTrainer(id, trainerId);
    }
}