package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Competency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompetencyRepository extends JpaRepository<Competency, Long> {

    // Toutes les compétences, triées par nom
    List<Competency> findAllByOrderByNameAsc();
}