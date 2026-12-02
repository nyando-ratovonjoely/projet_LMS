package com.spoonconsulting.lms.entity.status;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Une ligne de l'historique des statuts d'un admin (ACTIVE / INACTIVE).
// Deux admins : adminId = l'admin concerné, changedByAdminId = l'auteur du changement.
@Getter
@Entity
@Table(name = "admin_status_history")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_id", nullable = false)
    private Long adminId;

    @Column(name = "activation_status_id", nullable = false)
    private Short statusId;

    // null = le système (ex : admin initial créé au démarrage)
    @Column(name = "changed_by_admin_id")
    private Long changedByAdminId;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    @Column(length = 255)
    private String comment;

    public AdminStatusHistory(Long adminId, Short statusId, Long changedByAdminId) {
        this.adminId = adminId;
        this.statusId = statusId;
        this.changedByAdminId = changedByAdminId;
    }
}
