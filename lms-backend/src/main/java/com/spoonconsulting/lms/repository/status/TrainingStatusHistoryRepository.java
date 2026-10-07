package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.TrainingStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrainingStatusHistoryRepository extends JpaRepository<TrainingStatusHistory, Long> {

    // Dernière ligne de l'historique d'une formation = son statut actuel
    Optional<TrainingStatusHistory> findFirstByTrainingIdOrderByChangedAtDescIdDesc(Long trainingId);
}