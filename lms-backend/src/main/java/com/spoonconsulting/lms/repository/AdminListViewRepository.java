package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.AdminListView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminListViewRepository extends JpaRepository<AdminListView, Long> {

    // Tous les admins, triés par nom puis par prénom
    List<AdminListView> findAllByOrderByLastNameAscFirstNameAsc();

    // Nombre d'admins dans un statut (ex : ACTIVE)
    long countByStatusCode(String statusCode);
}
