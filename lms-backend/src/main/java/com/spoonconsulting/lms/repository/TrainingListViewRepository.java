package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.TrainingListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainingListViewRepository extends JpaRepository<TrainingListView, Long> {

    // Toutes les formations, les plus récemment modifiées en premier
    List<TrainingListView> findAllByOrderByUpdatedAtDesc();

    // Les 5 formations les plus récemment créées
    List<TrainingListView> findTop5ByOrderByCreatedAtDesc();

    // Certaines formations (par leurs ids), triées par titre (fiche d'un formateur)
    List<TrainingListView> findByIdInOrderByTitleAsc(List<Long> ids);
}