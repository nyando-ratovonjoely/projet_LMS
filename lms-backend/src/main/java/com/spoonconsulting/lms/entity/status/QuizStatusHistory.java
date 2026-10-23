package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'un quiz (GENERATED / VALIDATED)
@Getter
@Entity
@Table(name = "quiz_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quiz_id", nullable = false)
    private Long quizId;

    @Column(name = "quiz_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public QuizStatusHistory(Long quizId, Short statusId, Long adminId) {
        this.quizId = quizId;
        this.statusId = statusId;
        this.adminId = adminId;
    }
}