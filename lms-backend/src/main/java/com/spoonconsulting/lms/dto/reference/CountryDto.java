package com.spoonconsulting.lms.dto.reference;

import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.TaxIdType;

import java.util.ArrayList;
import java.util.List;

public record CountryDto(Long id, String name, String abbreviation,
                         String phoneCode, List<TaxIdTypeDto> taxIdTypes) {

    // Convertit l'entité en DTO, avec ses identifiants fiscaux
    public static CountryDto from(Country country) {
        List<TaxIdTypeDto> taxIdTypes = new ArrayList<>();
        for (TaxIdType taxIdType : country.getTaxIdTypes()) {
            taxIdTypes.add(TaxIdTypeDto.from(taxIdType));
        }
        return new CountryDto(country.getId(), country.getName(),
                country.getAbbreviation(), country.getPhoneCode(), taxIdTypes);
    }
}