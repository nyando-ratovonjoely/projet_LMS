package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.session.SessionRequest;
import com.spoonconsulting.lms.service.SessionExportService;
import com.spoonconsulting.lms.service.SessionInvitationService;
import com.spoonconsulting.lms.service.TrainingSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.spoonconsulting.lms.dto.session.SessionListDto;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import java.util.Set;
import com.spoonconsulting.lms.dto.session.CancelSessionRequest;
import com.spoonconsulting.lms.dto.session.SessionDetailDto;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class TrainingSessionController {

    private final TrainingSessionService sessionService;
    private final SessionExportService sessionExportService;
    // Invitations de calendrier : appelées APRÈS le service (enregistrement déjà validé), sans aucune règle ici
    private final SessionInvitationService invitationService;

    // POST /api/sessions → créer une session (renvoie son id)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody SessionRequest request) {
        Long id = sessionService.create(request);
        invitationService.invite(id);
        return id;
    }

    // GET /api/sessions → liste des sessions
    @GetMapping
    public List<SessionListDto> getAll() {
        return sessionService.getAll();
    }

    // POST /api/sessions/export, corps [3, 1, 2] → fichier Excel de ces sessions, dans cet ordre
    // (les ids des lignes affichées dans la liste, avec ses filtres)
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody List<Long> ids) {
        byte[] file = sessionExportService.exportSessions(ids);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"sessions-" + LocalDate.now() + ".xlsx\"")
                .body(file);
    }

    // GET /api/sessions/5 → détail de la session 5
    @GetMapping("/{id}")
    public SessionDetailDto getById(@PathVariable Long id) {
        return sessionService.getById(id);
    }

    // PUT /api/sessions/5 → modifier la session 5
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @Valid @RequestBody SessionRequest request) {
        Set<Long> previousTrainerIds = invitationService.currentTrainerIds(id);
        sessionService.update(id, request);
        invitationService.inviteAdded(id, previousTrainerIds);
    }

    // PATCH /api/sessions/5/cancel → annuler la session 5 (avec un motif)
    @PatchMapping("/{id}/cancel")
    public void cancel(@PathVariable Long id, @Valid @RequestBody CancelSessionRequest request) {
        sessionService.cancel(id, request.reason());
        invitationService.cancel(id, request.reason());
    }

    // PATCH /api/sessions/5/replan → replanifier la session 5 (après une annulation)
    @PatchMapping("/{id}/replan")
    public void replan(@PathVariable Long id) {
        sessionService.replan(id);
        invitationService.invite(id);
    }
}