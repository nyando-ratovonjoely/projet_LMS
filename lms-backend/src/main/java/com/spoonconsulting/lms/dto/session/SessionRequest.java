package com.spoonconsulting.lms.dto.session;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

// Données envoyées par le formulaire de session
public record SessionRequest(

        @NotNull(message = "Training is required")
        Long trainingId,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotNull(message = "Delivery mode is required")
        Short deliveryModeId,

        @Min(value = 1, message = "Number of seats must be at least 1")
        Integer maxParticipants,

        @Size(max = 500, message = "Link: 500 characters maximum")
        String meetingLink,

        Long countryId,

        Long roomId,

        List<Long> trainerIds
) {
}