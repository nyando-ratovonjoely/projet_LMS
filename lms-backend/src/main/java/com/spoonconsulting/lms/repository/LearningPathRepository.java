package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.LearningPath;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningPathRepository extends JpaRepository<LearningPath, Long> {

    // Les parcours qui contiennent une formation (dans l'une de leurs sections)
    List<LearningPath> findDistinctBySectionsTrainingsTrainingId(Long trainingId);
}