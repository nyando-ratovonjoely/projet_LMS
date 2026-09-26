package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CountryRepository extends JpaRepository<Country, Long> {
}