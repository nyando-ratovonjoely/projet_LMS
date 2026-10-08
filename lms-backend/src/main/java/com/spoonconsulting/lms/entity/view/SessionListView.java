package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.time.LocalDate;

// Une ligne de la vue v_session_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_session_list")
public class SessionListView {

    @Id
    private Long id;

    @Column(name = "training_id")
    private Long trainingId;

    @Column(name = "training_title")
    private String trainingTitle;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "delivery_mode_id")
    private Short deliveryModeId;

    @Column(name = "delivery_mode_code")
    private String deliveryModeCode;

    @Column(name = "delivery_mode_label")
    private String deliveryModeLabel;

    @Column(name = "max_participants")
    private Integer maxParticipants;

    @Column(name = "meeting_link")
    private String meetingLink;

    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "country_name")
    private String countryName;

    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "room_name")
    private String roomName;

    @Column(name = "session_status_id")
    private Short statusId;

    @Column(name = "status_code")
    private String statusCode;

    @Column(name = "status_label")
    private String statusLabel;

    @Column(name = "trainer_count")
    private Long trainerCount;

    @Column(name = "trainer_names", columnDefinition = "text")
    private String trainerNames;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "status_comment")
    private String statusComment;
}