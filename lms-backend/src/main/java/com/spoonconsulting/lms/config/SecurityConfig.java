package com.spoonconsulting.lms.config;

import com.spoonconsulting.lms.security.AdminLoginSuccessHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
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
                        .requestMatchers("/oauth2/**", "/login/**", "/error").permitAll()
                        // Tout le reste (y compris /api/files/**) : admin connecté obligatoire
                        .anyRequest().authenticated())
                // Pas connecté → 401 (le frontend affiche alors /login), jamais de page HTML
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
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

    // Prépare la redirection vers Salesforce en ajoutant le "code_challenge" (PKCE)
    private DefaultOAuth2AuthorizationRequestResolver pkceResolver(ClientRegistrationRepository repository) {
        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(repository, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return resolver;
    }
}
