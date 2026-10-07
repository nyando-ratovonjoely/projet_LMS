package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'un parcours (DRAFT / PUBLISHED / ARCHIVED)
@Getter
@Entity
@Table(name = "learning_path_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LearningPathStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "learning_path_id", nullable = false)
    private Long learningPathId;

    @Column(name = "learning_path_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public LearningPathStatusHistory(Long learningPathId, Short statusId, Long adminId) {
        this.learningPathId = learningPathId;
        this.statusId = statusId;
        this.adminId = adminId;
    }
}