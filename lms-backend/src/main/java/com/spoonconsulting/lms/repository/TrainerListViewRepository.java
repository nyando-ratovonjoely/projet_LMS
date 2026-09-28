package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.TrainerListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainerListViewRepository extends JpaRepository<TrainerListView, Long> {

    // Tous les formateurs, triés par nom puis par prénom
    List<TrainerListView> findAllByOrderByLastNameAscFirstNameAsc();
}