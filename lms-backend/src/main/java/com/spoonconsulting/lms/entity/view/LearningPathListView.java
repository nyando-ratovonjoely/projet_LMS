package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

// Une ligne de la vue v_learning_path_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_learning_path_list")
public class LearningPathListView {

    @Id
    private Long id;

    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "learning_path_status_id")
    private Short statusId;

    @Column(name = "status_code")
    private String statusCode;

    @Column(name = "status_label")
    private String statusLabel;

    @Column(name = "section_count")
    private Long sectionCount;

    @Column(name = "training_count")
    private Long trainingCount;

    @Column(name = "total_days")
    private BigDecimal totalDays;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "training_ids", columnDefinition = "text")
    private String trainingIds;
}