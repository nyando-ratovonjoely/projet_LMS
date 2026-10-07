package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.SessionListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SessionListViewRepository extends JpaRepository<SessionListView, Long> {

    // Toutes les sessions, de la plus lointaine à la plus ancienne (date de début)
    List<SessionListView> findAllByOrderByStartDateDesc();
}