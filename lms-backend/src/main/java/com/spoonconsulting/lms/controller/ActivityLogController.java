package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.activity.ActivityLogPageDto;
import com.spoonconsulting.lms.dto.activity.ActivityLogQuery;
import com.spoonconsulting.lms.service.ActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// Journal d'activité global (lecture seule)
@RestController
@RequestMapping("/api/activity-log")
@RequiredArgsConstructor
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    // GET /api/activity-log?admin=3&entityType=TRAINING&action=UPDATED&from=2026-12-01&to=2026-12-07&search=flow&page=1&size=20
    // Tous les paramètres sont facultatifs ; sans période : les 7 derniers jours
    @GetMapping
    public ActivityLogPageDto search(
            @RequestParam(required = false) String admin,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return activityLogService.search(new ActivityLogQuery(admin, entityType, action, from, to, search, page, size));
    }
}
