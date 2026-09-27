package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

// Une entreprise externe (table company)
@Getter
@Setter
@Entity
@Table(name = "company")
public class Company extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 255)
    private String address;

    // Simple id du pays (le nom du pays sera affiché grâce à une vue)
    @Column(name = "country_id", nullable = false)
    private Long countryId;

    @Column(columnDefinition = "text")
    private String brief;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    // Les identifiants fiscaux de l'entreprise (ex : NIF, STAT)
    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CompanyTaxId> taxIds = new ArrayList<>();
}