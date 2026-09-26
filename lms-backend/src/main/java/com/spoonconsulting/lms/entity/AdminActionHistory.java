package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Entity
@Table(name = "admin_action_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminActionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "action_type_id", nullable = false)
    private Short actionTypeId;

    @Column(name = "entity_name", nullable = false, length = 50)
    private String entityName;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @CreationTimestamp
    @Column(name = "action_date", nullable = false, updatable = false)
    private Instant actionDate;

    @OneToMany(mappedBy = "history", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdminActionFieldChange> fieldChanges = new ArrayList<>();

    public AdminActionHistory(Long adminId, Short actionTypeId, String entityName, Long entityId) {
        this.adminId = adminId;
        this.actionTypeId = actionTypeId;
        this.entityName = entityName;
        this.entityId = entityId;
    }

    public void addFieldChange(String fieldName, String oldValue, String newValue) {
        fieldChanges.add(new AdminActionFieldChange(this, fieldName, oldValue, newValue));
    }
}