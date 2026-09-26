package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.AdminActionHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminActionHistoryRepository extends JpaRepository<AdminActionHistory, Long> {
}