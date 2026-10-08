package com.spoonconsulting.lms.repository.dashboard;

import com.spoonconsulting.lms.entity.view.DashboardKpiView;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashboardKpiViewRepository extends JpaRepository<DashboardKpiView, Integer> {
}