package com.spoonconsulting.lms.repository.status;

import com.spoonconsulting.lms.entity.status.CompanyStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyStatusHistoryRepository extends JpaRepository<CompanyStatusHistory, Long> {

    // Dernière ligne de l'historique d'une entreprise = son statut actuel
    Optional<CompanyStatusHistory> findFirstByCompanyIdOrderByChangedAtDescIdDesc(Long companyId);

    // Tout l'historique d'une entreprise, du plus ancien au plus récent (chronologie)
    List<CompanyStatusHistory> findByCompanyIdOrderByChangedAtAscIdAsc(Long companyId);
}