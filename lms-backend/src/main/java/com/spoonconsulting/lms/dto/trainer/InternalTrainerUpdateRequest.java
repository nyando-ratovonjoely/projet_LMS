package com.spoonconsulting.lms.dto.trainer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Modification d'un formateur interne : seule la spécialité appartient au LMS
public record InternalTrainerUpdateRequest(

        @NotBlank(message = "Specialty is required")
        @Size(max = 200, message = "200 characters maximum")
        String specialty
) {
}
