package com.spoonconsulting.lms.dto.company;

import com.spoonconsulting.lms.entity.Company;
import com.spoonconsulting.lms.entity.CompanyTaxId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Toutes les informations d'une entreprise, pour la page détail et le formulaire de modification
public record CompanyDetailDto(
        Long id,
        String name,
        String email,
        String phone,
        String address,
        Long countryId,
        String brief,
        Boolean active,
        List<CompanyTaxIdDto> taxIds,
        Instant createdAt,
        Instant updatedAt
) {
    public static CompanyDetailDto from(Company company) {
        List<CompanyTaxIdDto> taxIds = new ArrayList<>();
        for (CompanyTaxId taxId : company.getTaxIds()) {
            taxIds.add(CompanyTaxIdDto.from(taxId));
        }
        return new CompanyDetailDto(company.getId(), company.getName(), company.getEmail(),
                company.getPhone(), company.getAddress(), company.getCountryId(),
                company.getBrief(), company.getActive(), taxIds,
                company.getCreatedAt(), company.getUpdatedAt());
    }
}