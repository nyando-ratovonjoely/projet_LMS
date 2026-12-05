package com.spoonconsulting.lms.controller;

import com.spoonconsulting.lms.dto.admin.AdminListDto;
import com.spoonconsulting.lms.dto.admin.AdminRequest;
import com.spoonconsulting.lms.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Administrateurs : liste, ajout, désactivation, réactivation (pas de suppression ni de modification)
@RestController
@RequestMapping("/api/admins")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    // GET /api/admins → la liste, avec le statut actuel
    @GetMapping
    public List<AdminListDto> getAll() {
        return adminService.getAll();
    }

    // POST /api/admins → ajouter un admin à partir de son email (renvoie son id)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long create(@Valid @RequestBody AdminRequest request) {
        return adminService.create(request);
    }

    // PATCH /api/admins/5/deactivate → désactiver l'admin 5
    @PatchMapping("/{id}/deactivate")
    public void deactivate(@PathVariable Long id) {
        adminService.deactivate(id);
    }

    // PATCH /api/admins/5/activate → réactiver l'admin 5
    @PatchMapping("/{id}/activate")
    public void activate(@PathVariable Long id) {
        adminService.activate(id);
    }
}
