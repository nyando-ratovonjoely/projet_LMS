package com.spoonconsulting.lms.dto.session;

import com.spoonconsulting.lms.entity.view.SessionListView;

import java.time.Instant;
import java.time.LocalDate;

// Une session dans la liste, telle que Vue la reçoit
public record SessionListDto(
        Long id,
        Long trainingId,
        String trainingTitle,
        LocalDate startDate,
        LocalDate endDate,
        Short deliveryModeId,
        String deliveryModeCode,
        String deliveryModeLabel,
        Integer maxParticipants,
        String meetingLink,
        Long countryId,
        String countryName,
        Long roomId,
        String roomName,
        Short statusId,
        String statusCode,
        String statusLabel,
        Long trainerCount,
        String trainerNames,
        Instant createdAt,
        Instant updatedAt,
        String statusComment
) {
    public static SessionListDto from(SessionListView view) {
        return new SessionListDto(view.getId(), view.getTrainingId(), view.getTrainingTitle(),
                view.getStartDate(), view.getEndDate(),
                view.getDeliveryModeId(), view.getDeliveryModeCode(), view.getDeliveryModeLabel(),
                view.getMaxParticipants(), view.getMeetingLink(),
                view.getCountryId(), view.getCountryName(), view.getRoomId(), view.getRoomName(),
                view.getStatusId(), view.getStatusCode(), view.getStatusLabel(),
                view.getTrainerCount(), view.getTrainerNames(),
                view.getCreatedAt(), view.getUpdatedAt(), view.getStatusComment());
    }
}