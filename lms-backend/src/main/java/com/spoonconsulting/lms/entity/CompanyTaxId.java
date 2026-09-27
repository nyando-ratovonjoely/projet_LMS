package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Un identifiant fiscal d'une entreprise (table company_tax_id)
// Exemple : entreprise 5, type NIF, valeur "3001234567"
@Getter
@Setter
@Entity
@Table(name = "company_tax_id")
public class CompanyTaxId {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // L'entreprise à qui appartient cet identifiant
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    // Simple id du type d'identifiant (NIF, STAT, BRN, TAN)
    @Column(name = "tax_id_type_id", nullable = false)
    private Long taxIdTypeId;

    @Column(nullable = false, length = 50)
    private String value;
}