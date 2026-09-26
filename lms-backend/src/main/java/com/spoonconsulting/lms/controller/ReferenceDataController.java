package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.reference.CountryDto;
import com.spoonconsulting.lms.dto.reference.ReferenceDataResponse;
import com.spoonconsulting.lms.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    @GetMapping("/references")
    public ReferenceDataResponse getReferences() {
        return referenceDataService.getAllReferences();
    }

    @GetMapping("/countries")
    public List<CountryDto> getCountries() {
        return referenceDataService.getCountries();
    }
}