package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Un formateur, interne ou externe (table trainer)
@Getter
@Setter
@Entity
@Table(name = "trainer")
public class Trainer extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Simple id du type (INTERNAL ou EXTERNAL)
    @Column(name = "trainer_type_id", nullable = false)
    private Short trainerTypeId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(name = "country_id", nullable = false)
    private Long countryId;

    @Column(nullable = false, length = 200)
    private String specialty;

    // Rempli seulement pour un formateur externe
    @Column(name = "company_id")
    private Long companyId;

    // Rempli seulement pour un formateur interne
    @Column(name = "salesforce_employee_id", length = 100)
    private String salesforceEmployeeId;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;
}