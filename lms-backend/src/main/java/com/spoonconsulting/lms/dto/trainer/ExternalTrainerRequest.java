package com.spoonconsulting.lms.dto.trainer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Données envoyées par le formulaire d'un formateur externe (création et modification)
public record ExternalTrainerRequest(

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "100 caractères maximum")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "100 caractères maximum")
        String lastName,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 150, message = "150 caractères maximum")
        String email,

        @Size(max = 30, message = "30 caractères maximum")
        String phone,

        @NotNull(message = "Le pays est obligatoire")
        Long countryId,

        @NotNull(message = "L'entreprise est obligatoire pour un formateur externe")
        Long companyId,

        @NotBlank(message = "La spécialité est obligatoire")
        @Size(max = 200, message = "200 caractères maximum")
        String specialty
) {
}