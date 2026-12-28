package com.spoonconsulting.lms.security;

import com.spoonconsulting.lms.repository.AdminRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

// Connexion de démonstration, SANS Salesforce : existe seulement dans le profil "offline" (soutenance).
// Connecte l'admin initial de application-offline.yaml, avec la même règle et la même session que Salesforce :
// l'utilisateur rangé dans la session a la même forme qu'un utilisateur Salesforce (attribut "email"),
// donc CurrentAdminService, la vérification à chaque requête et les historiques fonctionnent sans changement.
@RestController
@Profile("offline")
public class DemoLoginController {

    private final AdminRepository adminRepository;
    private final String frontendUrl;
    private final String demoAdminEmail;
    private final HttpSessionSecurityContextRepository sessionRepository = new HttpSessionSecurityContextRepository();

    public DemoLoginController(AdminRepository adminRepository,
                               @Value("${lms.frontend-url}") String frontendUrl,
                               @Value("${lms.security.initial-admin.email}") String demoAdminEmail) {
        this.adminRepository = adminRepository;
        this.frontendUrl = frontendUrl;
        this.demoAdminEmail = demoAdminEmail.trim().toLowerCase();
    }

    // POST /api/auth/demo-login (envoi d'un formulaire, pleine page) → session ouverte, retour au frontend
    @PostMapping("/api/auth/demo-login")
    public void demoLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Même règle que AdminLoginSuccessHandler : l'admin existe ET il est ACTIVE
        if (!isAdmin(demoAdminEmail)) {
            response.sendRedirect(frontendUrl + "/login?error=not_admin");
            return;
        }

        // Nouvel identifiant de session à la connexion (comme Spring Security après Salesforce)
        request.getSession();
        request.changeSessionId();

        // Utilisateur de même forme qu'un utilisateur Salesforce : seul l'email est utilisé par le LMS
        OAuth2User user = new DefaultOAuth2User(AuthorityUtils.createAuthorityList("OAUTH2_USER"),
                Map.of("email", demoAdminEmail), "email");
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new OAuth2AuthenticationToken(user, user.getAuthorities(), "salesforce"));
        SecurityContextHolder.setContext(context);
        sessionRepository.saveContext(context, request, response);   // gardé dans la session (JSESSIONID)

        response.sendRedirect(frontendUrl);
    }

    private boolean isAdmin(String email) {
        return !email.isEmpty()
                && adminRepository.findByEmailIgnoreCase(email).isPresent()
                && adminRepository.isActiveAdmin(email);
    }
}
