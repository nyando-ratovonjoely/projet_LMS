package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.LearningPath;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningPathRepository extends JpaRepository<LearningPath, Long> {
}