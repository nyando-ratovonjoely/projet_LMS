package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.company.CompanyDeactivationImpactDto;
import com.spoonconsulting.lms.dto.company.CompanyDetailDto;
import com.spoonconsulting.lms.dto.company.CompanyListDto;
import com.spoonconsulting.lms.dto.company.CompanyRequest;
import com.spoonconsulting.lms.service.CompanyService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    // GET /api/companies/5 → détail de l'entreprise 5
    @GetMapping("/{id}")
    public CompanyDetailDto getById(@PathVariable Long id) {
        return companyService.getById(id);
    }

    // POST /api/companies → créer une entreprise
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyDetailDto create(@Valid @RequestBody CompanyRequest request) {
        return companyService.create(request);
    }

    // PUT /api/companies/5 → modifier l'entreprise 5
    @PutMapping("/{id}")
    public CompanyDetailDto update(@PathVariable Long id,
                                   @Valid @RequestBody CompanyRequest request) {
        return companyService.update(id, request);
    }

    // GET /api/companies/5/deactivation-impact → conséquences de la désactivation (fenêtre d'alerte)
    @GetMapping("/{id}/deactivation-impact")
    public CompanyDeactivationImpactDto getDeactivationImpact(@PathVariable Long id) {
        return companyService.getDeactivationImpact(id);
    }

    // PATCH /api/companies/5/deactivate → désactiver l'entreprise 5 (et ses formateurs actifs)
    @PatchMapping("/{id}/deactivate")
    public CompanyDetailDto deactivate(@PathVariable Long id) {
        return companyService.setActive(id, false);
    }

    // PATCH /api/companies/5/activate → réactiver l'entreprise 5
    @PatchMapping("/{id}/activate")
    public CompanyDetailDto activate(@PathVariable Long id) {
        return companyService.setActive(id, true);
    }
}