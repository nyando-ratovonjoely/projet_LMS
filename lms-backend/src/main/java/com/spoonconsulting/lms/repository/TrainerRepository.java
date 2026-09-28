package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {

    // Un formateur a-t-il déjà cet email ? (création)
    boolean existsByEmail(String email);

    // Un AUTRE formateur a-t-il déjà cet email ? (modification)
    boolean existsByEmailAndIdNot(String email, Long id);
}