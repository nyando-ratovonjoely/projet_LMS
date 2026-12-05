package com.spoonconsulting.lms.security;

import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Au démarrage : crée le premier admin (lms.security.initial-admin.*) s'il n'existe pas.
// Une base neuve a ainsi toujours un admin, sans mettre d'email dans Git.
// Comme un admin ajouté par l'API : rôle ADMIN, historique (logCreate) et statut ACTIVE, sans auteur (système).
@Component
public class InitialAdminCreator {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminCreator.class);

    private final AdminRepository adminRepository;
    private final AdminService adminService;
    private final String email;
    private final String firstName;
    private final String lastName;

    public InitialAdminCreator(AdminRepository adminRepository,
                               AdminService adminService,
                               @Value("${lms.security.initial-admin.email:}") String email,
                               @Value("${lms.security.initial-admin.first-name:}") String firstName,
                               @Value("${lms.security.initial-admin.last-name:}") String lastName) {
        this.adminRepository = adminRepository;
        this.adminService = adminService;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void createInitialAdmin() {
        if (!shouldCreate()) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase();
        adminService.saveNewAdmin(normalizedEmail, firstName, lastName);
        log.info("Initial admin created: {}", normalizedEmail);
    }

    // Règle : un email est renseigné et aucun admin ne l'utilise encore
    private boolean shouldCreate() {
        if (email == null || email.isBlank()) {
            return false;
        }
        return !adminRepository.existsByEmailIgnoreCase(email.trim());
    }
}
