package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'un formateur (ACTIVE / INACTIVE)
@Getter
@Entity
@Table(name = "trainer_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainerStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trainer_id", nullable = false)
    private Long trainerId;

    @Column(name = "activation_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public TrainerStatusHistory(Long trainerId, Short statusId, Long adminId) {
        this(trainerId, statusId, adminId, null);
    }

    // Avec un commentaire (ex : désactivation par la synchronisation Salesforce)
    public TrainerStatusHistory(Long trainerId, Short statusId, Long adminId, String comment) {
        this.trainerId = trainerId;
        this.statusId = statusId;
        this.adminId = adminId;
        this.comment = comment;
    }
}