package com.spoonconsulting.lms.dto.trainer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Création d'un formateur interne : l'employé choisi dans Salesforce + sa spécialité.
// Les autres informations (nom, email, pays...) sont relues dans Salesforce.
public record InternalTrainerRequest(

        @NotBlank(message = "Employee is required")
        String salesforceEmployeeId,

        @NotBlank(message = "Specialty is required")
        @Size(max = 200, message = "200 characters maximum")
        String specialty
) {
}
