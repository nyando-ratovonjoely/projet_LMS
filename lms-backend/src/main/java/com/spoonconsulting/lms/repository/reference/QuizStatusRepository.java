package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.QuizStatus;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface QuizStatusRepository extends JpaRepository<QuizStatus, Short> {
    
}
