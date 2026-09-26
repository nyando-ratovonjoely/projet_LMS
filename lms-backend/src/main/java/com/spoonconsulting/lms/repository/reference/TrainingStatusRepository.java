package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.TrainingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface TrainingStatusRepository extends JpaRepository<TrainingStatus, Short> {
    
}
