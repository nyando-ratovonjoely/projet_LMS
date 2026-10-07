package com.spoonconsulting.lms.dto.session;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

// Données envoyées par le formulaire de session
public record SessionRequest(

        @NotNull(message = "La formation est obligatoire")
        Long trainingId,

        @NotNull(message = "La date de début est obligatoire")
        LocalDate startDate,

        @NotNull(message = "La date de fin est obligatoire")
        LocalDate endDate,

        @NotNull(message = "Le mode est obligatoire")
        Short deliveryModeId,

        @Min(value = 1, message = "Le nombre de places doit être d'au moins 1")
        Integer maxParticipants,

        @Size(max = 500, message = "Lien : 500 caractères maximum")
        String meetingLink,

        Long countryId,

        Long roomId,

        List<Long> trainerIds
) {
}