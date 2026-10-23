package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// Une ligne de la vue v_dashboard_trainer_workload (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_dashboard_trainer_workload")
public class DashboardTrainerWorkloadView {

    @Id
    @Column(name = "trainer_id")
    private Long trainerId;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "training_count")
    private Long trainingCount;

    @Column(name = "session_count")
    private Long sessionCount;

    @Column(name = "total_count")
    private Long totalCount;
}