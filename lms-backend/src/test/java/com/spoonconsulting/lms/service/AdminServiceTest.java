package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.admin.AdminRequest;
import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.repository.AdminListViewRepository;
import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.security.CurrentAdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests unitaires des règles des administrateurs, SANS base de données (mocks Mockito)
@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private AdminRepository adminRepository;
    @Mock private AdminListViewRepository adminListViewRepository;
    @Mock private StatusHistoryService statusHistoryService;
    @Mock private AuditService auditService;
    @Mock private ReferenceDataService referenceDataService;
    @Mock private CurrentAdminService currentAdminService;

    @InjectMocks private AdminService adminService;

    // ---------- DÉCOUPAGE DU NOM ----------

    // Un point, plusieurs points, un tiret, des majuscules, un point vide
    @ParameterizedTest
    @CsvSource({
            "jean.randria@spoon.com,              Jean,      Randria",
            "marie.claire.rakoto@spoon.com,       Marie,     Claire Rakoto",
            "jean-paul.randria@spoon.com,         Jean-Paul, Randria",
            "JEAN.RANDRIA@SPOON.COM,              Jean,      Randria",
            "anne.marie-louise.dupont@spoon.com,  Anne,      Marie-Louise Dupont",
            "jean..randria@spoon.com,             Jean,      Randria"
    })
    void splitName_givesFirstNameAndLastName(String email, String firstName, String lastName) {
        AdminService.AdminName name = AdminService.splitName(email);

        assertEquals(firstName, name.firstName());
        assertEquals(lastName, name.lastName());
    }

    // Sans point avant @ (ou sans @) : erreur 400 sur le champ email
    @ParameterizedTest
    @CsvSource({"jeanrandria@spoon.com", "jean.@spoon.com", "jean.randria"})
    void splitName_withoutTwoParts_isRefusedOnEmailField(String email) {
        BusinessException error = assertThrows(BusinessException.class, () -> AdminService.splitName(email));

        assertEquals("email", error.getField());
        assertEquals("The email must be in the form firstname.lastname@…", error.getMessage());
    }

    // ---------- AJOUT ----------

    // L'ajout : email en minuscules, nom déduit, rôle ADMIN, historique et ligne ACTIVE
    @Test
    void create_validEmail_savesAdminWithRoleActiveStatusAndHistory() {
        when(adminRepository.existsByEmailIgnoreCase("jean-paul.randria@spoon.com")).thenReturn(false);
        when(referenceDataService.getId("adminRoles", "ADMIN")).thenReturn((short) 1);
        when(adminRepository.save(any(Admin.class))).thenAnswer(invocation -> {
            Admin admin = invocation.getArgument(0);
            admin.setId(7L);   // id donné par la base
            return admin;
        });

        Long id = adminService.create(new AdminRequest("  Jean-Paul.Randria@Spoon.com "));

        ArgumentCaptor<Admin> saved = ArgumentCaptor.forClass(Admin.class);
        verify(adminRepository).save(saved.capture());
        assertEquals(7L, id);
        assertEquals("jean-paul.randria@spoon.com", saved.getValue().getEmail());
        assertEquals("Jean-Paul", saved.getValue().getFirstName());
        assertEquals("Randria", saved.getValue().getLastName());
        assertEquals((short) 1, saved.getValue().getRoleId());
        assertNull(saved.getValue().getPassword());
        verify(auditService).logCreate(eq(AuditedEntity.ADMIN), eq(7L), any());
        verify(statusHistoryService).changeAdminStatus(7L, "ACTIVE");
    }

    // Règle : l'email doit être libre, quel que soit le statut de l'admin qui l'utilise
    @Test
    void create_emailAlreadyUsed_isRefusedOnEmailField() {
        when(adminRepository.existsByEmailIgnoreCase("jean.randria@spoon.com")).thenReturn(true);

        BusinessException error = assertThrows(BusinessException.class,
                () -> adminService.create(new AdminRequest("jean.randria@spoon.com")));

        assertEquals("email", error.getField());
        assertEquals("This email is already used by another administrator", error.getMessage());
        verify(adminRepository, never()).save(any());
        verify(statusHistoryService, never()).changeAdminStatus(anyLong(), anyString());
    }

    // ---------- DÉSACTIVATION ET RÉACTIVATION ----------

    // L'admin 5 existe, avec le statut donné
    private void givenAdmin(boolean active) {
        when(adminRepository.findById(5L)).thenReturn(Optional.of(new Admin()));
        when(statusHistoryService.isAdminActive(5L)).thenReturn(active);
    }

    // Règle : un admin ne peut pas se désactiver lui-même
    @Test
    void deactivate_ownAccount_isRefused() {
        givenAdmin(true);
        when(currentAdminService.getCurrentAdminId()).thenReturn(5L);

        BusinessException error = assertThrows(BusinessException.class, () -> adminService.deactivate(5L));

        assertEquals("You cannot deactivate your own account", error.getMessage());
        verify(statusHistoryService, never()).changeAdminStatus(anyLong(), anyString());
    }

    // Règle : il reste toujours au moins un admin actif
    @Test
    void deactivate_lastActiveAdmin_isRefused() {
        givenAdmin(true);
        when(currentAdminService.getCurrentAdminId()).thenReturn(1L);
        when(adminListViewRepository.countByStatusCode("ACTIVE")).thenReturn(1L);

        BusinessException error = assertThrows(BusinessException.class, () -> adminService.deactivate(5L));

        assertEquals("At least one administrator must remain active", error.getMessage());
        verify(statusHistoryService, never()).changeAdminStatus(anyLong(), anyString());
    }

    // Règle : un admin déjà inactif n'est pas désactivé une deuxième fois
    @Test
    void deactivate_alreadyInactive_isRefused() {
        givenAdmin(false);

        BusinessException error = assertThrows(BusinessException.class, () -> adminService.deactivate(5L));

        assertEquals("This administrator is already inactive", error.getMessage());
        verify(statusHistoryService, never()).changeAdminStatus(anyLong(), anyString());
    }

    // Un autre admin, alors qu'il en reste d'autres actifs : ligne INACTIVE ajoutée
    @Test
    void deactivate_anotherAdmin_addsInactiveLine() {
        givenAdmin(true);
        when(currentAdminService.getCurrentAdminId()).thenReturn(1L);
        when(adminListViewRepository.countByStatusCode("ACTIVE")).thenReturn(2L);

        adminService.deactivate(5L);

        verify(statusHistoryService).changeAdminStatus(5L, "INACTIVE");
    }

    // Règle : un admin déjà actif n'est pas réactivé
    @Test
    void activate_alreadyActive_isRefused() {
        givenAdmin(true);

        BusinessException error = assertThrows(BusinessException.class, () -> adminService.activate(5L));

        assertEquals("This administrator is already active", error.getMessage());
        verify(statusHistoryService, never()).changeAdminStatus(anyLong(), anyString());
    }

    // Un admin inactif est réactivé : ligne ACTIVE ajoutée
    @Test
    void activate_inactiveAdmin_addsActiveLine() {
        givenAdmin(false);

        adminService.activate(5L);

        verify(statusHistoryService).changeAdminStatus(5L, "ACTIVE");
    }
}
