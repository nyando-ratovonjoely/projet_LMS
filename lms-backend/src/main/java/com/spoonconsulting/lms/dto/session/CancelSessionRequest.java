package com.spoonconsulting.lms.dto.session;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Motif d'annulation d'une session
public record CancelSessionRequest(

        @NotBlank(message = "Le motif d'annulation est obligatoire")
        @Size(max = 255, message = "Motif : 255 caractères maximum")
        String reason
) {
}