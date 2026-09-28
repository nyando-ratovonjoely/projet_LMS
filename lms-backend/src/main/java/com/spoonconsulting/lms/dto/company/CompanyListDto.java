package com.spoonconsulting.lms.dto.company;

import com.spoonconsulting.lms.entity.view.CompanyListView;

import java.time.Instant;

// Une entreprise dans la liste, telle que Vue la reçoit
public record CompanyListDto(
        Long id,
        String name,
        String email,
        String phone,
        Long countryId,
        String countryName,
        Boolean active,
        Long trainerCount,
        Instant createdAt,
        String address
) {
    public static CompanyListDto from(CompanyListView view) {
        return new CompanyListDto(view.getId(), view.getName(), view.getEmail(),
                view.getPhone(), view.getCountryId(), view.getCountryName(),
                view.getActive(), view.getTrainerCount(), view.getCreatedAt(),
                view.getAddress());
    }
}