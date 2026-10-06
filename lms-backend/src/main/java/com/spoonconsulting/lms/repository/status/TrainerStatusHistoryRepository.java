package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.TrainerStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrainerStatusHistoryRepository extends JpaRepository<TrainerStatusHistory, Long> {

    // Dernière ligne de l'historique d'un formateur = son statut actuel
    Optional<TrainerStatusHistory> findFirstByTrainerIdOrderByChangedAtDescIdDesc(Long trainerId);
}