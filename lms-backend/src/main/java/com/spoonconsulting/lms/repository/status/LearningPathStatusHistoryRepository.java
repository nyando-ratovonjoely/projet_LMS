package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.LearningPathStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearningPathStatusHistoryRepository extends JpaRepository<LearningPathStatusHistory, Long> {

    // Dernière ligne de l'historique d'un parcours = son statut actuel
    Optional<LearningPathStatusHistory> findFirstByLearningPathIdOrderByChangedAtDescIdDesc(Long learningPathId);

    // Tout l'historique d'un parcours, du plus ancien au plus récent (chronologie)
    List<LearningPathStatusHistory> findByLearningPathIdOrderByChangedAtAscIdAsc(Long learningPathId);
}