package com.spoonconsulting.lms.dto.company;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// Données envoyées par le formulaire entreprise (création et modification)
public record CompanyRequest(

        @NotBlank(message = "Name is required")
        @Size(max = 200, message = "200 characters maximum")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email is not valid")
        @Size(max = 150, message = "150 characters maximum")
        String email,

        @Size(max = 30, message = "30 characters maximum")
        String phone,

        @Size(max = 255, message = "255 characters maximum")
        String address,

        @NotNull(message = "Country is required")
        Long countryId,

        String brief,

        @Valid
        List<CompanyTaxIdDto> taxIds
) {
}