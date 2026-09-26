package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Getter
@Entity
@Immutable
@Table(name = "v_admin_action_history")
public class AdminActionHistoryView {

    @Id
    private Long id;

    @Column(name = "action_id")
    private Long actionId;

    @Column(name = "action_date")
    private Instant actionDate;

    @Column(name = "action_code")
    private String actionCode;

    @Column(name = "action_label")
    private String actionLabel;

    @Column(name = "entity_name")
    private String entityName;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "admin_name", columnDefinition = "text")
    private String adminName;

    @Column(name = "field_name")
    private String fieldName;

    @Column(name = "old_value", columnDefinition = "text")
    private String oldValue;

    @Column(name = "new_value", columnDefinition = "text")
    private String newValue;
}