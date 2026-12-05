package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.ActivityLogView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface ActivityLogViewRepository extends JpaRepository<ActivityLogView, String> {

    // Une page du journal, avec des filtres facultatifs (un filtre null ou vide est ignoré).
    // systemOnly = true : seulement les passages automatiques (pas d'auteur + commentaire automatique).
    // Le tri (date décroissante) et la page sont donnés par "pageable".
    @Query("SELECT v FROM ActivityLogView v"
            + " WHERE v.occurredAt >= :from AND v.occurredAt < :to"
            + " AND (:adminId IS NULL OR v.adminId = :adminId)"
            + " AND (:systemOnly = false OR (v.adminId IS NULL AND v.detail = :automaticComment))"
            + " AND (:entityType IS NULL OR v.entityType = :entityType)"
            + " AND (:actionKind IS NULL OR v.actionKind = :actionKind)"
            + " AND (:search = '' OR LOWER(v.entityName) LIKE :search)")
    Page<ActivityLogView> search(@Param("from") Instant from,
                                 @Param("to") Instant to,
                                 @Param("adminId") Long adminId,
                                 @Param("systemOnly") boolean systemOnly,
                                 @Param("automaticComment") String automaticComment,
                                 @Param("entityType") String entityType,
                                 @Param("actionKind") String actionKind,
                                 @Param("search") String search,
                                 Pageable pageable);
}
