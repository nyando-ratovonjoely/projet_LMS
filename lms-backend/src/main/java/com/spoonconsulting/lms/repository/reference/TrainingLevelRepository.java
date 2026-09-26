package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.TrainingLevel;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface TrainingLevelRepository extends JpaRepository<TrainingLevel, Short> {
    
}
