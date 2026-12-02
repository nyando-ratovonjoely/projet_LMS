package com.spoonconsulting.lms.dto.admin;

import com.spoonconsulting.lms.entity.view.AdminListView;

import java.time.Instant;

// Un admin dans la liste, tel que Vue le reçoit (ni rôle ni mot de passe)
public record AdminListDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        String statusCode,
        String statusLabel,
        Instant createdAt
) {
    public static AdminListDto from(AdminListView view) {
        return new AdminListDto(view.getId(), view.getFirstName(), view.getLastName(), view.getEmail(),
                view.getStatusCode(), view.getStatusLabel(), view.getCreatedAt());
    }
}
