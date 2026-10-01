package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

// Une ligne de la vue v_training_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_training_list")
public class TrainingListView {

    @Id
    private Long id;

    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "number_of_days")
    private BigDecimal numberOfDays;

    @Column(name = "category_id")
    private Short categoryId;

    @Column(name = "category_label")
    private String categoryLabel;

    @Column(name = "training_status_id")
    private Short statusId;

    @Column(name = "status_code")
    private String statusCode;

    @Column(name = "status_label")
    private String statusLabel;

    @Column(name = "level_label")
    private String levelLabel;

    @Column(name = "delivery_mode_label")
    private String deliveryModeLabel;

    @Column(name = "target_roles", columnDefinition = "text")
    private String targetRoles;

    @Column(name = "module_count")
    private Long moduleCount;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}