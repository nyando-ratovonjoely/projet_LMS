package com.spoonconsulting.lms.dto.auth;

import com.spoonconsulting.lms.entity.Admin;

// L'admin connecté, tel que Vue le reçoit (affiché dans le menu)
public record CurrentAdminDto(
        Long id,
        String firstName,
        String lastName,
        String email
) {
    public static CurrentAdminDto from(Admin admin) {
        return new CurrentAdminDto(admin.getId(), admin.getFirstName(),
                admin.getLastName(), admin.getEmail());
    }
}
