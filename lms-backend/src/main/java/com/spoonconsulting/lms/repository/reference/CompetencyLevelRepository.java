package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.CompetencyLevel;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface CompetencyLevelRepository extends JpaRepository<CompetencyLevel, Short> {
    
}
