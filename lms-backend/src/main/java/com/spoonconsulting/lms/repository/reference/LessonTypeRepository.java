package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.LessonType  ;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface LessonTypeRepository extends JpaRepository<LessonType, Short> {
    
}
