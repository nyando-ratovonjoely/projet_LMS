package com.spoonconsulting.lms.repository.dashboard;

import com.spoonconsulting.lms.entity.view.DashboardTrainerWorkloadView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DashboardTrainerWorkloadViewRepository extends JpaRepository<DashboardTrainerWorkloadView, Long> {

    // Les 5 formateurs les plus chargés (seulement ceux qui ont au moins une affectation)
    List<DashboardTrainerWorkloadView> findTop5ByTotalCountGreaterThanOrderByTotalCountDesc(Long minimum);
}