package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.trainer.TrainerListDto;
import com.spoonconsulting.lms.service.TrainerExportService;
import com.spoonconsulting.lms.service.TrainerService;
import com.spoonconsulting.lms.service.TrainerSyncService;
import com.spoonconsulting.lms.dto.trainer.SyncResultDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.spoonconsulting.lms.dto.trainer.ExternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.TrainerDetailDto;
import com.spoonconsulting.lms.dto.trainer.TrainerProfileDto;
import com.spoonconsulting.lms.dto.trainer.InternalTrainerRequest;
import com.spoonconsulting.lms.dto.trainer.InternalTrainerUpdateRequest;
import com.spoonconsulting.lms.salesforce.SalesforceEmployee;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PatchMapping;

import java.util.List;

@RestController
@RequestMapping("/api/trainers")
@RequiredArgsConstructor
public class TrainerController {

    private final TrainerService trainerService;
    private final TrainerSyncService trainerSyncService;
    private final TrainerExportService trainerExportService;

    // GET /api/trainers → liste des formateurs
    @GetMapping
    public List<TrainerListDto> getAll() {
        return trainerService.getAll();
    }

    // POST /api/trainers/export, corps [3, 1, 2] → fichier Excel de ces formateurs, dans cet ordre
    // (les ids des lignes affichées dans la liste, avec ses filtres)
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody List<Long> ids) {
        byte[] file = trainerExportService.exportTrainers(ids);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"trainers-" + LocalDate.now() + ".xlsx\"")
                .body(file);
    }

    // GET /api/trainers/5/profile → fiche du formateur 5 (informations, formations, sessions)
    @GetMapping("/{id}/profile")
    public TrainerProfileDto getProfile(@PathVariable Long id) {
        return trainerService.getProfile(id);
    }

    // GET /api/trainers/5 → détail du formateur 5
    @GetMapping("/{id}")
    public TrainerDetailDto getById(@PathVariable Long id) {
        return trainerService.getById(id);
    }

    // POST /api/trainers/external → créer un formateur externe
    @PostMapping("/external")
    @ResponseStatus(HttpStatus.CREATED)
    public TrainerDetailDto createExternal(@Valid @RequestBody ExternalTrainerRequest request) {
        return trainerService.createExternal(request);
    }

    // PUT /api/trainers/external/5 → modifier le formateur externe 5
    @PutMapping("/external/{id}")
    public TrainerDetailDto updateExternal(@PathVariable Long id,
                                           @Valid @RequestBody ExternalTrainerRequest request) {
        return trainerService.updateExternal(id, request);
    }

    // POST /api/trainers/sync-salesforce → synchroniser les formateurs internes avec Salesforce (résumé)
    // (même méthode que la tâche de nuit ; ici, l'auteur des changements est l'admin connecté)
    @PostMapping("/sync-salesforce")
    public SyncResultDto syncWithSalesforce() {
        return trainerSyncService.synchronize(false);
    }

    // GET /api/trainers/internal/candidates → employés Salesforce actifs pas encore formateurs
    @GetMapping("/internal/candidates")
    public List<SalesforceEmployee> getInternalCandidates() {
        return trainerService.getInternalCandidates();
    }

    // POST /api/trainers/internal → créer un formateur interne à partir d'un employé Salesforce
    @PostMapping("/internal")
    @ResponseStatus(HttpStatus.CREATED)
    public TrainerDetailDto createInternal(@Valid @RequestBody InternalTrainerRequest request) {
        return trainerService.createInternal(request);
    }

    // PUT /api/trainers/5/internal → modifier la spécialité du formateur interne 5
    @PutMapping("/{id}/internal")
    public TrainerDetailDto updateInternal(@PathVariable Long id,
                                           @Valid @RequestBody InternalTrainerUpdateRequest request) {
        return trainerService.updateInternal(id, request);
    }

    // PATCH /api/trainers/5/deactivate → désactiver le formateur 5
    @PatchMapping("/{id}/deactivate")
    public TrainerDetailDto deactivate(@PathVariable Long id) {
        return trainerService.setActive(id, false);
    }

    // PATCH /api/trainers/5/activate → réactiver le formateur 5
    @PatchMapping("/{id}/activate")
    public TrainerDetailDto activate(@PathVariable Long id) {
        return trainerService.setActive(id, true);
    }
}