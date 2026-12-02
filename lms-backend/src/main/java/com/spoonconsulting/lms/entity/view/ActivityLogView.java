package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// Une ligne de la vue v_activity_log (lecture seule) : une action du contenu ou un changement de statut
@Getter
@Entity
@Immutable
@Table(name = "v_activity_log")
public class ActivityLogView {

    // Clé unique de la ligne, ex : "C-15" (contenu) ou "S-COMPANY-8" (statut)
    @Id
    @Column(name = "row_key")
    private String rowKey;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    // Auteur (null si personne : passage automatique, ou ancienne action sans admin)
    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "admin_name")
    private String adminName;

    // COMPANY, TRAINER, TRAINING, LEARNING_PATH, TRAINING_SESSION, QUIZ, ADMIN
    @Column(name = "entity_type")
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    // Nom de l'élément (null s'il n'existe plus)
    @Column(name = "entity_name")
    private String entityName;

    // Id du lien : la formation pour une session ou un quiz, sinon l'élément lui-même
    @Column(name = "link_id")
    private Long linkId;

    // CREATED, UPDATED ou STATUS
    @Column(name = "action_kind")
    private String actionKind;

    // "Created", "Updated" ou "Ancien → Nouveau"
    private String action;

    // Champs modifiés, ou commentaire du statut (motif, "Automatic update (dates)"…)
    private String detail;
}
