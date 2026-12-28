package com.spoonconsulting.lms.config;

import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.security.AdminLoginSuccessHandler;
import com.spoonconsulting.lms.security.CurrentAdminService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

// Sécurité de toute l'application : connexion de l'admin avec Salesforce
// (OAuth 2.0 Authorization Code + OpenID Connect, avec PKCE)
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   ClientRegistrationRepository clientRegistrationRepository,
                                                   AdminLoginSuccessHandler adminLoginSuccessHandler,
                                                   AdminRepository adminRepository,
                                                   Environment environment,
                                                   @Value("${lms.frontend-url}") String frontendUrl) throws Exception {
        http
                // CORS : on réutilise les règles de CorsConfig (frontend sur le port 5173)
                .cors(Customizer.withDefaults())
                // CSRF désactivé : l'API n'est appelée que par notre frontend (origine autorisée par CORS)
                // et le cookie de session est "SameSite=Lax" par défaut : un autre site
                // ne peut donc pas envoyer de requête POST/PUT/DELETE avec ce cookie
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Adresses de la connexion Salesforce et page d'erreur : libres
                        // (+ connexion de démonstration, seulement dans le profil "offline")
                        .requestMatchers(publicPaths(environment)).permitAll()
                        // Tout le reste (y compris /api/files/**) : admin connecté ET actif obligatoire,
                        // vérifié à chaque requête (un admin désactivé pendant sa session est refusé tout de suite)
                        .anyRequest().access(activeAdmin(adminRepository)))
                // Pas connecté → 401 (le frontend affiche alors /login), jamais de page HTML
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        // Connecté mais plus admin actif → session fermée + 401 (même effet que "pas connecté")
                        .accessDeniedHandler(closeSessionAndReturn401()))
                .oauth2Login(oauth2 -> oauth2
                        // PKCE obligatoire côté Salesforce : on l'active même si le client a un secret
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(pkceResolver(clientRegistrationRepository)))
                        // Après la connexion : vérification que le compte est un admin du LMS
                        .successHandler(adminLoginSuccessHandler)
                        .failureUrl(frontendUrl + "/login?error"))
                // Déconnexion : POST /api/auth/logout → session supprimée, réponse 200
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler()));
        return http.build();
    }

    // Adresses ouvertes sans connexion ; la connexion de démonstration n'est ouverte que dans le profil "offline"
    private String[] publicPaths(Environment environment) {
        if (environment.matchesProfiles("offline")) {
            return new String[]{"/oauth2/**", "/login/**", "/error", "/api/auth/demo-login"};
        }
        return new String[]{"/oauth2/**", "/login/**", "/error"};
    }

    // Règle de chaque requête : l'utilisateur connecté avec Salesforce est un admin ACTIF
    // (même requête que la connexion : AdminRepository.isActiveAdmin)
    private AuthorizationManager<RequestAuthorizationContext> activeAdmin(AdminRepository adminRepository) {
        return (authentication, context) -> {
            String email = CurrentAdminService.emailOf(authentication.get());
            return new AuthorizationDecision(email != null && adminRepository.isActiveAdmin(email));
        };
    }

    // Admin désactivé (ou retiré) pendant sa session : on ferme la session et on répond 401,
    // le frontend le renvoie alors à la page de connexion
    private AccessDeniedHandler closeSessionAndReturn401() {
        return (request, response, exception) -> {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
            response.sendError(HttpStatus.UNAUTHORIZED.value());
        };
    }

    // Prépare la redirection vers Salesforce en ajoutant le "code_challenge" (PKCE)
    private DefaultOAuth2AuthorizationRequestResolver pkceResolver(ClientRegistrationRepository repository) {
        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(repository, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return resolver;
    }
}
