package com.spoonconsulting.lms.security;

import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.repository.AdminRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

// Tests de la vérification de l'admin après la connexion Salesforce (sans base)
@ExtendWith(MockitoExtension.class)
class AdminLoginSuccessHandlerTest {

    private static final String FRONTEND_URL = "http://localhost:5173";

    @Mock private AdminRepository adminRepository;

    private AdminLoginSuccessHandler handler;

    @BeforeEach
    void setUp() {
        handler = new AdminLoginSuccessHandler(adminRepository, FRONTEND_URL);
    }

    // Utilisateur Salesforce connecté avec cet email
    private OAuth2AuthenticationToken salesforceUser(String email) {
        DefaultOAuth2User user = new DefaultOAuth2User(
                AuthorityUtils.createAuthorityList("OAUTH2_USER"), Map.of("email", email), "email");
        return new OAuth2AuthenticationToken(user, user.getAuthorities(), "salesforce");
    }

    @Test
    void adminEmail_redirectsToFrontend() throws Exception {
        when(adminRepository.findByEmailIgnoreCase("admin@spoon.com")).thenReturn(Optional.of(new Admin()));
        when(adminRepository.isActiveAdmin("admin@spoon.com")).thenReturn(true);   // V11 : l'admin doit être actif
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, salesforceUser("admin@spoon.com"));

        assertEquals(FRONTEND_URL, response.getRedirectedUrl());
    }

    @Test
    void unknownEmail_invalidatesSessionAndRedirectsToLoginError() throws Exception {
        when(adminRepository.findByEmailIgnoreCase("someone@spoon.com")).thenReturn(Optional.empty());
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, salesforceUser("someone@spoon.com"));

        assertEquals(FRONTEND_URL + "/login?error=not_admin", response.getRedirectedUrl());
        assertTrue(session.isInvalid());
    }

    // Règle : un admin INACTIF est refusé exactement comme un compte qui n'est pas admin
    @Test
    void inactiveAdmin_isRefusedLikeANonAdmin() throws Exception {
        when(adminRepository.findByEmailIgnoreCase("old.admin@spoon.com")).thenReturn(Optional.of(new Admin()));
        when(adminRepository.isActiveAdmin("old.admin@spoon.com")).thenReturn(false);
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, salesforceUser("old.admin@spoon.com"));

        assertEquals(FRONTEND_URL + "/login?error=not_admin", response.getRedirectedUrl());
        assertTrue(session.isInvalid());
    }
}
