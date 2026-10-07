package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'une entreprise (ACTIVE / INACTIVE)
@Getter
@Entity
@Table(name = "company_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanyStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(name = "activation_status_id", nullable = false)
    private Short statusId;

    @Column(name = "admin_id")
    private Long adminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public CompanyStatusHistory(Long companyId, Short statusId, Long adminId) {
        this.companyId = companyId;
        this.statusId = statusId;
        this.adminId = adminId;
    }
}