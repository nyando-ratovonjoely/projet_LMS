package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Training;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingRepository extends JpaRepository<Training, Long> {
}