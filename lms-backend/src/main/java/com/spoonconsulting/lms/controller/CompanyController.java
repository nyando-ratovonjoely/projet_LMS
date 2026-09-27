package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    // GET /api/companies → liste des entreprises
    @GetMapping
    public List<CompanyListDto> getAll() {
        return companyService.getAll();
    }
}