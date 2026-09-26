package com.spoonconsulting.lms.dto.reference;

import com.spoonconsulting.lms.entity.TaxIdType;

public record TaxIdTypeDto(Long id, String code, String label) {

    // Convertit l'entité en DTO
    public static TaxIdTypeDto from(TaxIdType taxIdType) {
        return new TaxIdTypeDto(taxIdType.getId(), taxIdType.getCode(), taxIdType.getLabel());
    }
}