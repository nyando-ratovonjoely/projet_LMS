package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'une session (PLANNED / IN_PROGRESS / COMPLETED / CANCELLED)
@Getter
@Entity
@Table(name = "training_session_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainingSessionStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "training_session_id", nullable = false)
    private Long sessionId;

    @Column(name = "session_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public TrainingSessionStatusHistory(Long sessionId, Short statusId, Long adminId) {
        this(sessionId, statusId, adminId, null);
    }

    // Avec un commentaire (ex : motif d'annulation)
    public TrainingSessionStatusHistory(Long sessionId, Short statusId, Long adminId, String comment) {
        this.sessionId = sessionId;
        this.statusId = statusId;
        this.adminId = adminId;
        this.comment = comment;
    }
}