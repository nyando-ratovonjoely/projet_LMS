package com.spoonconsulting.lms.service;

import com.spoonconsulting.lms.dto.dashboard.DashboardDto;
import com.spoonconsulting.lms.dto.dashboard.DashboardDto.CategoryCount;
import com.spoonconsulting.lms.dto.dashboard.DashboardDto.Kpi;
import com.spoonconsulting.lms.dto.dashboard.DashboardDto.TrainerWorkload;
import com.spoonconsulting.lms.dto.session.SessionListDto;
import com.spoonconsulting.lms.dto.training.TrainingListDto;
import com.spoonconsulting.lms.entity.view.DashboardCategoryView;
import com.spoonconsulting.lms.entity.view.DashboardKpiView;
import com.spoonconsulting.lms.entity.view.DashboardTrainerWorkloadView;
import com.spoonconsulting.lms.entity.view.SessionListView;
import com.spoonconsulting.lms.entity.view.TrainingListView;
import com.spoonconsulting.lms.repository.SessionListViewRepository;
import com.spoonconsulting.lms.repository.TrainingListViewRepository;
import com.spoonconsulting.lms.repository.dashboard.DashboardCategoryViewRepository;
import com.spoonconsulting.lms.repository.dashboard.DashboardKpiViewRepository;
import com.spoonconsulting.lms.repository.dashboard.DashboardTrainerWorkloadViewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final DashboardKpiViewRepository kpiRepository;
    private final DashboardCategoryViewRepository categoryRepository;
    private final DashboardTrainerWorkloadViewRepository workloadRepository;
    private final SessionListViewRepository sessionListViewRepository;
    private final TrainingListViewRepository trainingListViewRepository;

    // Tout le dashboard, calculé par les vues SQL
    @Transactional(readOnly = true)
    public DashboardDto get() {
        return new DashboardDto(
                getKpi(),
                getTrainingsByCategory(),
                getTopTrainers(),
                getSessionsWithoutTrainer(),
                getUpcomingSessions(),
                getRecentTrainings());
    }

    // Compteurs : l'unique ligne de v_dashboard_kpi
    private Kpi getKpi() {
        DashboardKpiView v = kpiRepository.findAll().get(0);
        return new Kpi(v.getPublishedTrainings(), v.getDraftTrainings(), v.getArchivedTrainings(),
                v.getActiveInternalTrainers(), v.getActiveExternalTrainers(),
                v.getTotalCompanies(), v.getActiveCompanies(),
                v.getActiveSessions(), v.getSessionsWithoutTrainer(),
                v.getActiveLearningPaths(), v.getCoveredTrainings());
    }

    // Formations par catégorie (seulement les catégories non vides)
    private List<CategoryCount> getTrainingsByCategory() {
        List<CategoryCount> result = new ArrayList<>();
        for (DashboardCategoryView v : categoryRepository.findByTrainingCountGreaterThanOrderByTrainingCountDesc(0L)) {
            result.add(new CategoryCount(v.getCategoryLabel(), v.getTrainingCount()));
        }
        return result;
    }

    // Les 5 formateurs les plus chargés
    private List<TrainerWorkload> getTopTrainers() {
        List<TrainerWorkload> result = new ArrayList<>();
        for (DashboardTrainerWorkloadView v : workloadRepository.findTop5ByTotalCountGreaterThanOrderByTotalCountDesc(0L)) {
            result.add(new TrainerWorkload(v.getTrainerId(), v.getFirstName(), v.getLastName(),
                    v.getTrainingCount(), v.getSessionCount(), v.getTotalCount()));
        }
        return result;
    }

    // Les 4 premières sessions à venir ou en cours qui n'ont pas de formateur
    private List<SessionListDto> getSessionsWithoutTrainer() {
        List<SessionListDto> result = new ArrayList<>();
        for (SessionListView v : sessionListViewRepository
                .findTop4ByTrainerCountAndStatusCodeInOrderByStartDateAsc(0L, List.of("PLANNED", "IN_PROGRESS"))) {
            result.add(SessionListDto.from(v));
        }
        return result;
    }

    // Les 5 prochaines sessions planifiées, à partir d'aujourd'hui
    private List<SessionListDto> getUpcomingSessions() {
        List<SessionListDto> result = new ArrayList<>();
        for (SessionListView v : sessionListViewRepository
                .findTop5ByStartDateGreaterThanEqualAndStatusCodeOrderByStartDateAsc(LocalDate.now(), "PLANNED")) {
            result.add(SessionListDto.from(v));
        }
        return result;
    }

    // Les 5 formations les plus récemment créées
    private List<TrainingListDto> getRecentTrainings() {
        List<TrainingListDto> result = new ArrayList<>();
        for (TrainingListView v : trainingListViewRepository.findTop5ByOrderByCreatedAtDesc()) {
            result.add(TrainingListDto.from(v));
        }
        return result;
    }
}