package com.spoonconsulting.lms.dto.reference;

import com.spoonconsulting.lms.entity.Competency;

public record CompetencyDto(Long id, String name) {

    public static CompetencyDto from(Competency competence) {
        return new CompetencyDto(competence.getId(), competence.getName());
    }
}