package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.CompanyListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyListViewRepository extends JpaRepository<CompanyListView, Long> {

    // Toutes les entreprises, triées par nom
    List<CompanyListView> findAllByOrderByNameAsc();
}