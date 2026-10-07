package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.learningpath.LearningPathRequest;
import com.spoonconsulting.lms.service.LearningPathService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.spoonconsulting.lms.dto.learningpath.LearningPathListDto;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@RestController
@RequestMapping("/api/learning-paths")
@RequiredArgsConstructor
public class LearningPathController {

    private final LearningPathService learningPathService;

    // POST /api/learning-paths → créer un parcours (renvoie son id)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody LearningPathRequest request) {
        return learningPathService.create(request);
    }

    // GET /api/learning-paths → liste des parcours
    @GetMapping
    public List<LearningPathListDto> getAll() {
        return learningPathService.getAll();
    }
}