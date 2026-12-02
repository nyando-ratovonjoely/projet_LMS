package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.TrainingSessionStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TrainingSessionStatusHistoryRepository extends JpaRepository<TrainingSessionStatusHistory, Long> {

    // Dernière ligne de l'historique d'une session = son statut actuel
    Optional<TrainingSessionStatusHistory> findFirstBySessionIdOrderByChangedAtDescIdDesc(Long sessionId);

    // Tout l'historique d'une session, du plus ancien au plus récent (chronologie)
    List<TrainingSessionStatusHistory> findBySessionIdOrderByChangedAtAscIdAsc(Long sessionId);
}