package com.spoonconsulting.lms.dto.trainer;

import com.spoonconsulting.lms.entity.Trainer;

import java.time.Instant;

// Toutes les informations d'un formateur, pour le formulaire de modification
public record TrainerDetailDto(
        Long id,
        Short trainerTypeId,
        String firstName,
        String lastName,
        String email,
        String phone,
        Long countryId,
        Long companyId,
        String specialty,
        String salesforceEmployeeId,
        Boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    // Le statut actif/inactif vient de l'historique des statuts (passé en paramètre)
    public static TrainerDetailDto from(Trainer trainer, boolean active) {
        return new TrainerDetailDto(trainer.getId(), trainer.getTrainerTypeId(),
                trainer.getFirstName(), trainer.getLastName(), trainer.getEmail(),
                trainer.getPhone(), trainer.getCountryId(), trainer.getCompanyId(),
                trainer.getSpecialty(), trainer.getSalesforceEmployeeId(), active,
                trainer.getCreatedAt(), trainer.getUpdatedAt());
    }
}