package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
}