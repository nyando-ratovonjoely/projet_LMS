package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.QuizStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuizStatusHistoryRepository extends JpaRepository<QuizStatusHistory, Long> {

    // Dernière ligne de l'historique d'un quiz = son statut actuel
    Optional<QuizStatusHistory> findFirstByQuizIdOrderByChangedAtDescIdDesc(Long quizId);
}