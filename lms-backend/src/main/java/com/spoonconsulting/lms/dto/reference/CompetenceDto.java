package com.spoonconsulting.lms.dto.reference;

import com.spoonconsulting.lms.entity.Competence;

public record CompetenceDto(Long id, String name) {

    public static CompetenceDto from(Competence competence) {
        return new CompetenceDto(competence.getId(), competence.getName());
    }
}