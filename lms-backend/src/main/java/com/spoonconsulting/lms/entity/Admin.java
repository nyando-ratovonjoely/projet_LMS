package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

// Un administrateur du LMS (table admin)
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

    // Email (enregistré en minuscules)
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    // Rôle (table admin_role, V11) : toujours ADMIN pour l'instant, utilisé par aucune règle
    @Column(name = "role_id", nullable = false)
    private Short roleId;

    // Pas de connexion : reste null
    @Column(length = 255)
    private String password;
}
