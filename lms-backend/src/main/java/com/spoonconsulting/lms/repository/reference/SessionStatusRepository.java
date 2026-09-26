package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface SessionStatusRepository extends JpaRepository<SessionStatus, Short> {
    
}
