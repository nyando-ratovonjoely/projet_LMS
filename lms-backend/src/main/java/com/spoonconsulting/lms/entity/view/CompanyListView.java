package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// Une ligne de la vue v_company_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_company_list")
public class CompanyListView {

    @Id
    private Long id;

    private String name;

    private String email;

    private String phone;

    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "country_name")
    private String countryName;

    @Column(name = "is_active")
    private Boolean active;

    @Column(name = "trainer_count")
    private Long trainerCount;

    @Column(name = "created_at")
    private Instant createdAt;

    private String address;
}