package com.spoonconsulting.lms.dto.company;

import com.spoonconsulting.lms.entity.CompanyTaxId;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Un identifiant fiscal de l'entreprise (ex : type 1 = NIF, valeur "3001234567")
// Sert à la fois pour l'envoi (détail) et la réception (formulaire)
public record CompanyTaxIdDto(

        @NotNull(message = "Identifier type is required")
        Long taxIdTypeId,

        @NotBlank(message = "Identifier value is required")
        @Size(max = 50, message = "50 characters maximum")
        String value
) {

    public static CompanyTaxIdDto from(CompanyTaxId taxId) {
        return new CompanyTaxIdDto(taxId.getTaxIdTypeId(), taxId.getValue());
    }
}