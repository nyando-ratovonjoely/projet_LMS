package com.spoonconsulting.lms.entity.reference;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "lesson_type")

public class LessonType extends ReferenceEntity {
    
}
