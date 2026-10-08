package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// Une ligne de la vue v_dashboard_training_by_category (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_dashboard_training_by_category")
public class DashboardCategoryView {

    @Id
    @Column(name = "category_id")
    private Short categoryId;

    @Column(name = "category_label")
    private String categoryLabel;

    @Column(name = "training_count")
    private Long trainingCount;
}