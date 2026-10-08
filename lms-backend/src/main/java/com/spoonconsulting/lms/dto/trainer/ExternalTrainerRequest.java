package com.spoonconsulting.lms.dto.trainer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Données envoyées par le formulaire d'un formateur externe (création et modification)
public record ExternalTrainerRequest(

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "100 characters maximum")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "100 characters maximum")
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email is not valid")
        @Size(max = 150, message = "150 characters maximum")
        String email,

        @Size(max = 30, message = "30 characters maximum")
        String phone,

        @NotNull(message = "Country is required")
        Long countryId,

        @NotNull(message = "Company is required for an external trainer")
        Long companyId,

        @NotBlank(message = "Specialty is required")
        @Size(max = 200, message = "200 characters maximum")
        String specialty
) {
}