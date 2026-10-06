package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'une formation (DRAFT / PUBLISHED / ARCHIVED)
@Getter
@Entity
@Table(name = "training_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrainingStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "training_id", nullable = false)
    private Long trainingId;

    @Column(name = "training_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public TrainingStatusHistory(Long trainingId, Short statusId, Long adminId) {
        this.trainingId = trainingId;
        this.statusId = statusId;
        this.adminId = adminId;
    }
}