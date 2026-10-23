package com.spoonconsulting.lms.dto.session;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Motif d'annulation d'une session
public record CancelSessionRequest(

        @NotBlank(message = "Cancellation reason is required")
        @Size(max = 255, message = "Reason: 255 characters maximum")
        String reason
) {
}