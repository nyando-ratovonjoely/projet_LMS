package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Training;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TrainingRepository extends JpaRepository<Training, Long> {

    // Ids des formations où ce formateur est affecté (table training_trainer)
    @Query("SELECT t.id FROM Training t JOIN t.trainerIds trainerId WHERE trainerId = :trainerId")
    List<Long> findIdsByTrainerId(@Param("trainerId") Long trainerId);
}
