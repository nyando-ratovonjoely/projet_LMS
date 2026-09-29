package com.spoonconsulting.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Une compétence liée à une formation, avec son niveau
// @Embeddable : ce n'est pas une entité, juste un "morceau" de ligne de training_competency
@Getter
@Setter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class TrainingCompetency {

    @Column(name = "competency_id", nullable = false)
    private Long competencyId;

    @Column(name = "competency_level_id", nullable = false)
    private Short competencyLevelId;
}