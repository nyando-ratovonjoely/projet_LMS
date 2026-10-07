package com.spoonconsulting.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Une formation dans une section, avec sa position
// @Embeddable : un "morceau" de ligne de learning_path_section_training (pas une entité)
@Getter
@Setter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class LearningPathSectionTraining {

    @Column(name = "training_id", nullable = false)
    private Long trainingId;

    @Column(nullable = false)
    private Integer position;
}