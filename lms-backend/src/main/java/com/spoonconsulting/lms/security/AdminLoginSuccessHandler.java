package com.spoonconsulting.lms.security;

import com.spoonconsulting.lms.repository.AdminRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Appelé juste après la connexion Salesforce réussie :
// seul un compte présent dans la table admin peut utiliser le LMS
@Component
public class AdminLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AdminRepository adminRepository;
    private final String frontendUrl;

    public AdminLoginSuccessHandler(AdminRepository adminRepository,
                                    @Value("${lms.frontend-url}") String frontendUrl) {
        this.adminRepository = adminRepository;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        String email = CurrentAdminService.emailOf(authentication);
        if (isAdmin(email)) {
            // Session ouverte : retour au frontend
            response.sendRedirect(frontendUrl);
        } else {
            // Compte Salesforce valide mais pas admin du LMS : on le déconnecte
            logOut(request);
            response.sendRedirect(frontendUrl + "/login?error=not_admin");
        }
    }

    // Règle : l'email Salesforce doit être celui d'un admin de la table admin, et cet admin doit être ACTIVE
    // (un admin inactif est refusé exactement comme un compte qui n'est pas admin)
    private boolean isAdmin(String email) {
        return email != null
                && adminRepository.findByEmailIgnoreCase(email).isPresent()
                && adminRepository.isActiveAdmin(email);
    }

    // Supprime la session et oublie l'utilisateur connecté
    private void logOut(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}
