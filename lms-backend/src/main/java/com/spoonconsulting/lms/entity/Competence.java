package com.spoonconsulting.lms.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// Une compétence (table competence), en lecture seule
@Getter
@Entity
@Immutable
@Table(name = "competence")
public class Competence {

    @Id
    private Long id;

    private String name;
}