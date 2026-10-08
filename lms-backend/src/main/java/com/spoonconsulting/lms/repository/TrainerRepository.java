package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {

    // Un formateur a-t-il déjà cet email ? (création, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);

    // Un AUTRE formateur a-t-il déjà cet email ? (modification, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}