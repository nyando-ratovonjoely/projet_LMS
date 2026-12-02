package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Un administrateur du LMS (table admin) : il se connecte avec son compte Salesforce
@Getter
@Setter
@Entity
@Table(name = "admin")
public class Admin extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    // Même email que le compte Salesforce (enregistré en minuscules)
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    // Rôle (table admin_role, V11) : toujours ADMIN pour l'instant, utilisé par aucune règle
    @Column(name = "role_id", nullable = false)
    private Short roleId;

    // Plus utilisé depuis la connexion Salesforce (V7) : reste null
    @Column(length = 255)
    private String password;
}
