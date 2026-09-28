package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.trainer.TrainerListDto;
import com.spoonconsulting.lms.service.TrainerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trainers")
@RequiredArgsConstructor
public class TrainerController {

    private final TrainerService trainerService;

    // GET /api/trainers → liste des formateurs
    @GetMapping
    public List<TrainerListDto> getAll() {
        return trainerService.getAll();
    }
}