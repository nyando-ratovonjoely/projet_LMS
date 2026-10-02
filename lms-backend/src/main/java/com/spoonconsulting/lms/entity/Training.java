package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Une formation (table training)
@Getter
@Setter
@Entity
@Table(name = "training")
public class Training extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "category_id", nullable = false)
    private Short categoryId;

    @Column(name = "number_of_days", nullable = false, precision = 4, scale = 1)
    private BigDecimal numberOfDays;

    @Column(name = "delivery_mode_id", nullable = false)
    private Short deliveryModeId;

    @Column(name = "level_id", nullable = false)
    private Short levelId;

    @Column(name = "provider_type_id", nullable = false)
    private Short providerTypeId;

    @Column(name = "max_participants")
    private Integer maxParticipants;

    @Column(length = 131072)
    private String outline;

    @Column(length = 255)
    private String outcomes;

    @Column(name = "training_status_id", nullable = false)
    private Short trainingStatusId;

    // Public cible : simples ids des rôles (table training_target_role)
    @ElementCollection
    @CollectionTable(name = "training_target_role", joinColumns = @JoinColumn(name = "training_id"))
    @Column(name = "target_role_id")
    private Set<Short> targetRoleIds = new LinkedHashSet<>();

    // Compétences + niveau (table training_competency)
    @ElementCollection
    @CollectionTable(name = "training_competency", joinColumns = @JoinColumn(name = "training_id"))
    private List<TrainingCompetency> competencies = new ArrayList<>();

    // Formateurs affectés à la formation : simples ids (table training_trainer)
    @ElementCollection
    @CollectionTable(name = "training_trainer", joinColumns = @JoinColumn(name = "training_id"))
    @Column(name = "trainer_id")
    private Set<Long> trainerIds = new LinkedHashSet<>();

    // Modules, dans l'ordre
    @OneToMany(mappedBy = "training", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<TrainingModule> modules = new ArrayList<>();
}