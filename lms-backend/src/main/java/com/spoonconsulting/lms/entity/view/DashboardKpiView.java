package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// L'unique ligne de la vue v_dashboard_kpi (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_dashboard_kpi")
public class DashboardKpiView {

    @Id
    private Integer id;

    @Column(name = "published_trainings")
    private Long publishedTrainings;

    @Column(name = "draft_trainings")
    private Long draftTrainings;

    @Column(name = "archived_trainings")
    private Long archivedTrainings;

    @Column(name = "active_internal_trainers")
    private Long activeInternalTrainers;

    @Column(name = "active_external_trainers")
    private Long activeExternalTrainers;

    @Column(name = "total_companies")
    private Long totalCompanies;

    @Column(name = "active_companies")
    private Long activeCompanies;

    @Column(name = "active_sessions")
    private Long activeSessions;

    @Column(name = "sessions_without_trainer")
    private Long sessionsWithoutTrainer;

    @Column(name = "active_learning_paths")
    private Long activeLearningPaths;

    @Column(name = "covered_trainings")
    private Long coveredTrainings;
}