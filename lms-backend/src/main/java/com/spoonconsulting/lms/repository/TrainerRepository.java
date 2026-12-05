package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {

    // Un formateur a-t-il déjà cet email ? (création, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);

    // Un AUTRE formateur a-t-il déjà cet email ? (modification, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    // Cet employé Salesforce est-il déjà formateur ? (actif ou inactif)
    boolean existsBySalesforceEmployeeId(String salesforceEmployeeId);

    // Les Id Salesforce des employés déjà formateurs (en une seule requête)
    @Query("SELECT t.salesforceEmployeeId FROM Trainer t WHERE t.salesforceEmployeeId IS NOT NULL")
    List<String> findAllSalesforceEmployeeIds();

    // Les formateurs d'une entreprise (actifs et inactifs)
    List<Trainer> findByCompanyId(Long companyId);

    // Les formateurs internes (importés depuis Salesforce), pour la synchronisation
    List<Trainer> findBySalesforceEmployeeIdIsNotNull();
}