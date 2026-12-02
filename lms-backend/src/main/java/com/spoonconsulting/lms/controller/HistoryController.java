package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.history.HistoryDto;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.dto.history.TimelineEntryDto;
import com.spoonconsulting.lms.service.AuditService;
import com.spoonconsulting.lms.service.HistoryTimelineService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final AuditService auditService;
    private final HistoryTimelineService historyTimelineService;

    @GetMapping("/{entity}/{entityId}")
    public List<HistoryDto> getHistory(@PathVariable AuditedEntity entity,
                                       @PathVariable Long entityId) {
        return auditService.getHistory(entity, entityId);
    }

    // GET /api/history/TRAINING/5/timeline → historique simple (une ligne par action, statuts compris)
    // TRAINING, LEARNING_PATH, TRAINING_SESSION, COMPANY, TRAINER et ADMIN
    @GetMapping("/{entity}/{entityId}/timeline")
    public List<TimelineEntryDto> getTimeline(@PathVariable AuditedEntity entity,
                                              @PathVariable Long entityId) {
        return historyTimelineService.getTimeline(entity, entityId);
    }
}