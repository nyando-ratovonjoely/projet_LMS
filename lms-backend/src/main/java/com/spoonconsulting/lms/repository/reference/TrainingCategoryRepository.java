package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.TrainingCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingCategoryRepository extends JpaRepository<TrainingCategory, Short> {
}