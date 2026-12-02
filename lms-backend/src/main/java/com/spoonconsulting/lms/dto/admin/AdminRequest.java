package com.spoonconsulting.lms.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Ajout d'un admin : seulement son email (le prénom et le nom en sont déduits)
public record AdminRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Email is not valid")
        @Size(max = 150, message = "150 characters maximum")
        String email
) {
}
