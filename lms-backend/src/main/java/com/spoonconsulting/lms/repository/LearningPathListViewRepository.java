package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.LearningPathListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningPathListViewRepository extends JpaRepository<LearningPathListView, Long> {

    // Tous les parcours, les plus récemment modifiés en premier
    List<LearningPathListView> findAllByOrderByUpdatedAtDesc();
}