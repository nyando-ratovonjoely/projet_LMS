package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// Une section d'un parcours (table learning_path_section)
@Getter
@Setter
@Entity
@Table(name = "learning_path_section")
public class LearningPathSection extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "learning_path_id", nullable = false)
    private LearningPath learningPath;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private Integer position;

    // Formations de la section, dans l'ordre (table learning_path_section_training)
    @ElementCollection
    @CollectionTable(name = "learning_path_section_training",
            joinColumns = @JoinColumn(name = "learning_path_section_id"))
    @OrderBy("position")
    private List<LearningPathSectionTraining> trainings = new ArrayList<>();
}