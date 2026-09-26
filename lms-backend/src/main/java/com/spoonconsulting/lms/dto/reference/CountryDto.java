package com.spoonconsulting.lms.dto.reference;

import java.util.List;

public record CountryDto(Long id, String name, String abbreviation,
                         String phoneCode, List<TaxIdTypeDto> taxIdTypes) {
}