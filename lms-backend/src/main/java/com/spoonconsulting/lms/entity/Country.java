package com.spoonconsulting.lms.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Getter
@Entity
@Immutable
@Table(name = "country")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Country extends TimestampedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 5)
    private String abbreviation;

    @Column(name = "phone_code", nullable = false, length = 5)
    private String phoneCode;
}