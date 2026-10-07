package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.reference.CompetencyDto;
import com.spoonconsulting.lms.dto.reference.CountryDto;
import com.spoonconsulting.lms.dto.reference.ReferenceDto;
import com.spoonconsulting.lms.dto.reference.RoomDto;
import com.spoonconsulting.lms.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    @GetMapping("/references")
    public Map<String, List<ReferenceDto>> getReferences() {
        return referenceDataService.getAllReferences();
    }

    @GetMapping("/countries")
    public List<CountryDto> getCountries() {
        return referenceDataService.getCountries();
    }

    @GetMapping("/competencies")
    public List<CompetencyDto> getCompetencies() {
        return referenceDataService.getCompetencies();
    }

    @GetMapping("/rooms")
    public List<RoomDto> getRooms() {
        return referenceDataService.getRooms();
    }
}