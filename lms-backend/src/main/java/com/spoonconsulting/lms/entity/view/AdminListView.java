package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// Une ligne de la vue v_admin_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_admin_list")
public class AdminListView {

    @Id
    private Long id;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    private String email;

    @Column(name = "status_code")
    private String statusCode;

    @Column(name = "status_label")
    private String statusLabel;

    @Column(name = "created_at")
    private Instant createdAt;
}
