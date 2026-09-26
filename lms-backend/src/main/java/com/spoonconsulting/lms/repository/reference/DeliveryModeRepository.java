package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.DeliveryMode;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface DeliveryModeRepository extends JpaRepository<DeliveryMode, Short> {
    
}
