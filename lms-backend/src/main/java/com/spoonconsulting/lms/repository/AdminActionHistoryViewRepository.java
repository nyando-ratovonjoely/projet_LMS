package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.AdminActionHistoryView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminActionHistoryViewRepository extends JpaRepository<AdminActionHistoryView, Long> {

    List<AdminActionHistoryView> findByEntityNameAndEntityIdOrderByActionIdDescIdAsc(
            String entityName, Long entityId);
}