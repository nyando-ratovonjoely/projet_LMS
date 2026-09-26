package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.ActionType;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface ActionTypeRepository extends JpaRepository<ActionType, Short> {
    
}
