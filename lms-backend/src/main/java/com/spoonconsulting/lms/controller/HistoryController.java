package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.history.HistoryDto;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final AuditService auditService;

    @GetMapping("/{entity}/{entityId}")
    public List<HistoryDto> getHistory(@PathVariable AuditedEntity entity,
                                       @PathVariable Long entityId) {
        return auditService.getHistory(entity, entityId);
    }
}