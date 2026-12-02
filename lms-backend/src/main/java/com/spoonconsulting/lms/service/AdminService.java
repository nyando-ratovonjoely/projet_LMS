package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.admin.AdminListDto;
import com.spoonconsulting.lms.dto.admin.AdminRequest;
import com.spoonconsulting.lms.entity.Admin;
import com.spoonconsulting.lms.entity.enums.AuditedEntity;
import com.spoonconsulting.lms.entity.view.AdminListView;
import com.spoonconsulting.lms.exception.BusinessException;
import com.spoonconsulting.lms.exception.ResourceNotFoundException;
import com.spoonconsulting.lms.repository.AdminListViewRepository;
import com.spoonconsulting.lms.repository.AdminRepository;
import com.spoonconsulting.lms.security.CurrentAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Gestion des administrateurs : liste, ajout (à partir de l'email), désactivation, réactivation.
// Pas de suppression ni de modification.
@Service
@RequiredArgsConstructor
public class AdminService {

    // Message unique quand le prénom et le nom ne peuvent pas être déduits de l'email
    static final String EMAIL_FORM_MESSAGE = "The email must be in the form firstname.lastname@…";

    private final AdminRepository adminRepository;
    private final AdminListViewRepository adminListViewRepository;
    private final StatusHistoryService statusHistoryService;
    private final AuditService auditService;
    private final ReferenceDataService referenceDataService;
    private final CurrentAdminService currentAdminService;

    // Prénom et nom déduits d'un email
    record AdminName(String firstName, String lastName) {
    }

    // ---------- LISTE ----------

    // Tous les admins avec leur statut actuel (via la vue v_admin_list)
    @Transactional(readOnly = true)
    public List<AdminListDto> getAll() {
        List<AdminListDto> result = new ArrayList<>();
        for (AdminListView view : adminListViewRepository.findAllByOrderByLastNameAscFirstNameAsc()) {
            result.add(AdminListDto.from(view));
        }
        return result;
    }

    // ---------- AJOUT ----------

    // Ajout d'un admin à partir de son email : prénom et nom déduits, rôle ADMIN, statut ACTIVE
    @Transactional
    public Long create(AdminRequest request) {
        String email = request.email().trim().toLowerCase();

        // 1. Règles métier
        checkEmailIsFree(email);
        AdminName name = splitName(email);

        // 2. Enregistrer (avec le rôle, l'historique et le statut)
        return saveNewAdmin(email, name.firstName(), name.lastName());
    }

    // Enregistre un nouvel admin : rôle ADMIN, historique du contenu (logCreate) et ligne ACTIVE.
    // Utilisé par l'ajout (API) et par l'admin initial créé au démarrage (InitialAdminCreator).
    @Transactional
    public Long saveNewAdmin(String email, String firstName, String lastName) {
        Admin admin = new Admin();
        admin.setEmail(email);
        admin.setFirstName(firstName);
        admin.setLastName(lastName);
        admin.setRoleId(referenceDataService.getId("adminRoles", "ADMIN"));
        admin.setPassword(null); // connexion par Salesforce : aucun mot de passe stocké
        Admin saved = adminRepository.save(admin);

        // Historique : les valeurs de départ (le rôle n'y figure pas : il n'est affiché nulle part)
        auditService.logCreate(AuditedEntity.ADMIN, saved.getId(), snapshot(saved));

        // Statut de départ : ACTIVE (première ligne de l'historique des statuts)
        statusHistoryService.changeAdminStatus(saved.getId(), "ACTIVE");
        return saved.getId();
    }

    // ---------- DÉSACTIVATION ET RÉACTIVATION ----------

    @Transactional
    public void deactivate(Long id) {
        findAdmin(id);   // erreur 404 s'il n'existe pas

        // Règles métier
        if (!statusHistoryService.isAdminActive(id)) {
            throw new BusinessException("This administrator is already inactive");
        }
        checkNotCurrentAdmin(id);
        checkAnotherActiveAdminRemains();

        statusHistoryService.changeAdminStatus(id, "INACTIVE");
    }

    @Transactional
    public void activate(Long id) {
        findAdmin(id);   // erreur 404 s'il n'existe pas

        if (statusHistoryService.isAdminActive(id)) {
            throw new BusinessException("This administrator is already active");
        }

        statusHistoryService.changeAdminStatus(id, "ACTIVE");
    }

    // ---------- DÉCOUPAGE DU NOM ----------

    // Prénom = avant le premier point, nom = le reste (les points suivants deviennent des espaces).
    // Chaque mot commence par une majuscule ; les tirets sont gardés.
    // Ex : "jean-paul.randria@spoon.com" → "Jean-Paul" / "Randria"
    static AdminName splitName(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            throw new BusinessException("email", EMAIL_FORM_MESSAGE);
        }

        // Les morceaux entre les points (les morceaux vides, ex : "jean..randria", sont ignorés)
        List<String> words = new ArrayList<>();
        for (String part : email.substring(0, at).split("\\.")) {
            if (!part.isBlank()) {
                words.add(capitalize(part));
            }
        }
        if (words.size() < 2) {
            throw new BusinessException("email", EMAIL_FORM_MESSAGE);
        }

        String firstName = words.get(0);
        String lastName = String.join(" ", words.subList(1, words.size()));
        // Taille des colonnes first_name et last_name (VARCHAR(100))
        if (firstName.length() > 100 || lastName.length() > 100) {
            throw new BusinessException("email", "The first name and the last name must be 100 characters maximum");
        }
        return new AdminName(firstName, lastName);
    }

    // Majuscule au début du mot et après chaque tiret : "jean-paul" → "Jean-Paul"
    private static String capitalize(String word) {
        String[] pieces = word.toLowerCase().split("-", -1);
        for (int i = 0; i < pieces.length; i++) {
            if (!pieces[i].isEmpty()) {
                pieces[i] = Character.toUpperCase(pieces[i].charAt(0)) + pieces[i].substring(1);
            }
        }
        return String.join("-", pieces);
    }

    // ---------- RÈGLES MÉTIER ----------

    // Règle : l'email n'est pas déjà celui d'un admin, quel que soit son statut (majuscules ignorées)
    private void checkEmailIsFree(String email) {
        if (adminRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("email", "This email is already used by another administrator");
        }
    }

    // Règle : un admin ne peut pas se désactiver lui-même
    private void checkNotCurrentAdmin(Long id) {
        if (id.equals(currentAdminService.getCurrentAdminId())) {
            throw new BusinessException("You cannot deactivate your own account");
        }
    }

    // Règle : il reste toujours au moins un admin actif (filet de sécurité)
    private void checkAnotherActiveAdminRemains() {
        if (adminListViewRepository.countByStatusCode("ACTIVE") <= 1) {
            throw new BusinessException("At least one administrator must remain active");
        }
    }

    // ---------- OUTILS ----------

    private Admin findAdmin(Long id) {
        return adminRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator", id));
    }

    // Photo d'un admin pour l'historique du contenu (ni rôle, ni mot de passe, ni statut)
    private Map<String, String> snapshot(Admin admin) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("firstName", admin.getFirstName());
        values.put("lastName", admin.getLastName());
        values.put("email", admin.getEmail());
        return values;
    }
}
