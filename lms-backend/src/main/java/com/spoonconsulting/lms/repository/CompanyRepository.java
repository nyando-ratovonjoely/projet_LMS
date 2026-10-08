package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    // Une entreprise a-t-elle déjà cet email ? (création, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);

    // Une AUTRE entreprise a-t-elle déjà cet email ? (modification, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}