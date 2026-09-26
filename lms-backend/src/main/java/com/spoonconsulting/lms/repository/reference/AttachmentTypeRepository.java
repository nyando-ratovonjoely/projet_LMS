package com.spoonconsulting.lms.repository.reference;

import com.spoonconsulting.lms.entity.reference.AttachmentType;
import org.springframework.data.jpa.repository.JpaRepository;
    
public interface AttachmentTypeRepository extends JpaRepository<AttachmentType, Short> {
    
}
