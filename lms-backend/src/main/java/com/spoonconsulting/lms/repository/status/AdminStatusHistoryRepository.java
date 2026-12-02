package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.AdminStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminStatusHistoryRepository extends JpaRepository<AdminStatusHistory, Long> {

    // Dernière ligne de l'historique d'un admin = son statut actuel
    Optional<AdminStatusHistory> findFirstByAdminIdOrderByChangedAtDescIdDesc(Long adminId);

    // Tout l'historique d'un admin, du plus ancien au plus récent (chronologie)
    List<AdminStatusHistory> findByAdminIdOrderByChangedAtAscIdAsc(Long adminId);
}
