package com.spoonconsulting.lms.dto.trainer;

import com.spoonconsulting.lms.entity.view.TrainerListView;

import java.time.Instant;

// Un formateur dans la liste, tel que Vue le reçoit
public record TrainerListDto(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String specialty,
        Boolean active,
        String trainerTypeCode,
        String trainerTypeLabel,
        Long countryId,
        String countryName,
        String countryCode,
        Long companyId,
        String companyName,
        String companyEmail,
        String salesforceEmployeeId,
        Instant createdAt
) {
    public static TrainerListDto from(TrainerListView view) {
        return new TrainerListDto(view.getId(), view.getFirstName(), view.getLastName(),
                view.getEmail(), view.getPhone(), view.getSpecialty(), view.getActive(),
                view.getTrainerTypeCode(), view.getTrainerTypeLabel(),
                view.getCountryId(), view.getCountryName(), view.getCountryCode(),
                view.getCompanyId(), view.getCompanyName(), view.getCompanyEmail(),
                view.getSalesforceEmployeeId(), view.getCreatedAt());
    }
}