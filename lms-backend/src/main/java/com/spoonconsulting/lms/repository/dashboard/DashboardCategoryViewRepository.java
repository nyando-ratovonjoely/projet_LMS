package com.spoonconsulting.lms.repository.dashboard;

import com.spoonconsulting.lms.entity.view.DashboardCategoryView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DashboardCategoryViewRepository extends JpaRepository<DashboardCategoryView, Short> {

    // Catégories qui ont au moins une formation, de la plus fournie à la moins fournie
    List<DashboardCategoryView> findByTrainingCountGreaterThanOrderByTrainingCountDesc(Long minimum);
}