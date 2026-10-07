package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.session.SessionRequest;
import com.spoonconsulting.lms.service.TrainingSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.spoonconsulting.lms.dto.session.SessionListDto;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class TrainingSessionController {

    private final TrainingSessionService sessionService;

    // POST /api/sessions → créer une session (renvoie son id)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody SessionRequest request) {
        return sessionService.create(request);
    }

    // GET /api/sessions → liste des sessions
    @GetMapping
    public List<SessionListDto> getAll() {
        return sessionService.getAll();
    }
}