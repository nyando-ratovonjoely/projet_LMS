package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.TrainingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {

    // Ids des sessions où ce formateur est affecté (table session_trainer)
    @Query("SELECT s.id FROM TrainingSession s JOIN s.trainerIds trainerId WHERE trainerId = :trainerId")
    List<Long> findIdsByTrainerId(@Param("trainerId") Long trainerId);
}
