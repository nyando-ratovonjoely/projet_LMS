package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// Une salle de formation (table room), en lecture seule dans l'API
@Getter
@Entity
@Immutable
@Table(name = "room")
public class Room extends TimestampedEntity {

    @Id
    private Long id;

    @Column(name = "country_id", nullable = false)
    private Long countryId;

    @Column(nullable = false, length = 150)
    private String name;

    private Integer capacity;
}