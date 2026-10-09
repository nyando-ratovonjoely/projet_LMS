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
import com.spoonconsulting.lms.dto.learningpath.LearningPathDetailDto;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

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

    // GET /api/learning-paths/5 → détail du parcours 5 (sections et formations)
    @GetMapping("/{id}")
    public LearningPathDetailDto getById(@PathVariable Long id) {
        return learningPathService.getById(id);
    }

    // PATCH /api/learning-paths/5/publish → publier ou republier le parcours 5
    @PatchMapping("/{id}/publish")
    public void publish(@PathVariable Long id) {
        learningPathService.publish(id);
    }

    // PATCH /api/learning-paths/5/archive → archiver le parcours 5
    @PatchMapping("/{id}/archive")
    public void archive(@PathVariable Long id) {
        learningPathService.archive(id);
    }

    // PUT /api/learning-paths/5 → modifier le parcours 5
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @Valid @RequestBody LearningPathRequest request) {
        learningPathService.update(id, request);
    }
}