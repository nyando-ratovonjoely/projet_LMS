package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.TrainingSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, Long> {
}