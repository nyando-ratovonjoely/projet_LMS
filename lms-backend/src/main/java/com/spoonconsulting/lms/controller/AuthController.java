package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.auth.CurrentAdminDto;
import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.security.CurrentAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

// Connexion : la connexion et la déconnexion sont gérées par Spring Security (SecurityConfig).
// Ici, seulement "qui est connecté ?".
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final CurrentAdminService currentAdminService;

    // GET /api/auth/me → l'admin connecté (401 si personne)
    @GetMapping("/me")
    public ResponseEntity<CurrentAdminDto> me() {
        Optional<Admin> admin = currentAdminService.getCurrentAdmin();
        if (admin.isEmpty()) {
            // Session ouverte mais admin retiré de la table entre-temps
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(CurrentAdminDto.from(admin.get()));
    }
}
