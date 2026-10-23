package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.dashboard.DashboardDto;
import com.spoonconsulting.lms.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    // GET /api/dashboard → tout le dashboard en une réponse
    @GetMapping
    public DashboardDto get() {
        return dashboardService.get();
    }
}