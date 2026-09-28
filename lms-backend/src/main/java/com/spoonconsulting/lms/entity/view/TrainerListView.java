package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// Une ligne de la vue v_trainer_list (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_trainer_list")
public class TrainerListView {

    @Id
    private Long id;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    private String email;

    private String phone;

    private String specialty;

    @Column(name = "is_active")
    private Boolean active;

    @Column(name = "trainer_type_code")
    private String trainerTypeCode;

    @Column(name = "trainer_type_label")
    private String trainerTypeLabel;

    @Column(name = "country_id")
    private Long countryId;

    @Column(name = "country_name")
    private String countryName;

    @Column(name = "country_code")
    private String countryCode;

    @Column(name = "company_id")
    private Long companyId;

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "company_email")
    private String companyEmail;

    @Column(name = "salesforce_employee_id")
    private String salesforceEmployeeId;

    @Column(name = "created_at")
    private Instant createdAt;
}