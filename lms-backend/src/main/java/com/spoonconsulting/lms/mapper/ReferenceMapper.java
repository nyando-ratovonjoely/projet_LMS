package com.spoonconsulting.lms.mapper;

import com.spoonconsulting.lms.dto.reference.CountryDto;
import com.spoonconsulting.lms.dto.reference.ReferenceDto;
import com.spoonconsulting.lms.dto.reference.TaxIdTypeDto;
import com.spoonconsulting.lms.entity.Country;
import com.spoonconsulting.lms.entity.TaxIdType;
import com.spoonconsulting.lms.entity.reference.ReferenceEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReferenceMapper {

    public ReferenceDto toReferenceDto(ReferenceEntity entity) {
        return new ReferenceDto(entity.getId(), entity.getCode(), entity.getLabel());
    }

    public TaxIdTypeDto toTaxIdTypeDto(TaxIdType entity) {
        return new TaxIdTypeDto(entity.getId(), entity.getCode(), entity.getLabel());
    }

    public CountryDto toCountryDto(Country entity, List<TaxIdTypeDto> taxIdTypes) {
        return new CountryDto(entity.getId(), entity.getName(),
                entity.getAbbreviation(), entity.getPhoneCode(), taxIdTypes);
    }
}