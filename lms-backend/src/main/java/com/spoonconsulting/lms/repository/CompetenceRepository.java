package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Competence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {

    // Toutes les compétences, triées par nom
    List<Competence> findAllByOrderByNameAsc();
}