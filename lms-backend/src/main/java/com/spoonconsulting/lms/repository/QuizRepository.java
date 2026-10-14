package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    // Le quiz d'une formation (s'il existe)
    Optional<Quiz> findByTrainingId(Long trainingId);

    // La formation a-t-elle déjà un quiz ?
    boolean existsByTrainingId(Long trainingId);
}