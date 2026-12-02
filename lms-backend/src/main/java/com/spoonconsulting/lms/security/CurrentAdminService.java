package com.spoonconsulting.lms.security;

import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.repository.AdminRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Optional;

// Retrouve l'admin connecté (celui qui fait la requête en cours).
// Ne dépend que d'AdminRepository pour éviter les dépendances circulaires
// (AuditService et StatusHistoryService l'utilisent).
@Service
@RequiredArgsConstructor
public class CurrentAdminService {

    private final AdminRepository adminRepository;

    // L'admin connecté, ou vide si personne (ex : tâche au démarrage, tests)
    public Optional<Admin> getCurrentAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = emailOf(authentication);
        if (email == null) {
            return Optional.empty();
        }
        return adminRepository.findByEmailIgnoreCase(email);
    }

    // L'id de l'admin connecté, ou null si personne (rempli dans les historiques)
    public Long getCurrentAdminId() {
        Optional<Admin> admin = getCurrentAdmin();
        return admin.isPresent() ? admin.get().getId() : null;
    }

    // Email de l'utilisateur connecté avec Salesforce (OidcUser est aussi un OAuth2User)
    public static String emailOf(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof OAuth2User user) {
            return user.getAttribute("email");
        }
        return null;
    }
}
