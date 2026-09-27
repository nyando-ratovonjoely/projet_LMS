package com.spoonconsulting.lms.dto.company;

import com.spoonconsulting.lms.entity.CompanyTaxId;

// Un identifiant fiscal de l'entreprise (ex : type 1 = NIF, valeur "3001234567")
public record CompanyTaxIdDto(Long taxIdTypeId, String value) {

    public static CompanyTaxIdDto from(CompanyTaxId taxId) {
        return new CompanyTaxIdDto(taxId.getTaxIdTypeId(), taxId.getValue());
    }
}