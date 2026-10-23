package com.spoonconsulting.lms.dto.dashboard;

import com.spoonconsulting.lms.dto.session.SessionListDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;

import java.util.List;

// Tout le dashboard, en une seule réponse
public record DashboardDto(
        Kpi kpi,
        List<CategoryCount> trainingsByCategory,
        List<TrainerWorkload> topTrainers,
        List<SessionListDto> sessionsWithoutTrainer,
        List<SessionListDto> upcomingSessions,
        List<TrainingListDto> recentTrainings
) {

    // Les compteurs (vue v_dashboard_kpi)
    public record Kpi(
            Long publishedTrainings,
            Long draftTrainings,
            Long archivedTrainings,
            Long activeInternalTrainers,
            Long activeExternalTrainers,
            Long totalCompanies,
            Long activeCompanies,
            Long activeSessions,
            Long sessionsWithoutTrainer,
            Long activeLearningPaths,
            Long coveredTrainings
    ) {
    }

    // Nombre de formations d'une catégorie
    public record CategoryCount(String label, Long count) {
    }

    // Charge de travail d'un formateur
    public record TrainerWorkload(Long trainerId, String firstName, String lastName,
                                  Long trainingCount, Long sessionCount, Long totalCount) {
    }
}