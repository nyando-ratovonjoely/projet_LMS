package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

// Une session de formation (table training_session)
@Getter
@Setter
@Entity
@Table(name = "training_session")
public class TrainingSession extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "training_id", nullable = false)
    private Long trainingId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "delivery_mode_id", nullable = false)
    private Short deliveryModeId;

    @Column(name = "max_participants")
    private Integer maxParticipants;

    @Column(name = "meeting_link", length = 500)
    private String meetingLink;

    // Lieu : seulement en présentiel ou en hybride
    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "room_id")
    private Long roomId;

    // Formateurs de la session : simples ids (table session_trainer)
    @ElementCollection
    @CollectionTable(name = "session_trainer", joinColumns = @JoinColumn(name = "training_session_id"))
    @Column(name = "trainer_id")
    private Set<Long> trainerIds = new LinkedHashSet<>();
}