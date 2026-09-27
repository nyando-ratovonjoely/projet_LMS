package com.spoonconsulting.lms.dto.company;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Données envoyées par le formulaire entreprise (création et modification)
public record CompanyRequest(

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 200, message = "200 caractères maximum")
        String name,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150, message = "150 caractères maximum")
        String email,

        @Size(max = 30, message = "30 caractères maximum")
        String phone,

        @Size(max = 255, message = "255 caractères maximum")
        String address,

        @NotNull(message = "Le pays est obligatoire")
        Long countryId,

        String brief,

        @Valid
        List<CompanyTaxIdDto> taxIds
) {
}