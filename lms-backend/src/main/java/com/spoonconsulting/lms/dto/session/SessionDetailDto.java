package com.spoonconsulting.lms.dto.session;

import com.spoonconsulting.lms.entity.TrainingSession;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Une session complète, pour le formulaire de modification
public record SessionDetailDto(
        Long id,
        Long trainingId,
        LocalDate startDate,
        LocalDate endDate,
        Short deliveryModeId,
        Integer maxParticipants,
        String meetingLink,
        Long countryId,
        Long roomId,
        List<Long> trainerIds,
        String statusCode,
        Instant createdAt,
        Instant updatedAt
) {
    // Le statut vient de l'historique des statuts (passé en paramètre)
    public static SessionDetailDto from(TrainingSession session, String statusCode) {
        return new SessionDetailDto(session.getId(), session.getTrainingId(),
                session.getStartDate(), session.getEndDate(), session.getDeliveryModeId(),
                session.getMaxParticipants(), session.getMeetingLink(),
                session.getCountryId(), session.getRoomId(),
                new ArrayList<>(session.getTrainerIds()), statusCode,
                session.getCreatedAt(), session.getUpdatedAt());
    }
}