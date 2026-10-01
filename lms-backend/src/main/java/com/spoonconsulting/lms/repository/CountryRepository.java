package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CountryRepository extends JpaRepository<Country, Long> {

    // Tous les pays, triés par nom
    List<Country> findAllByOrderByNameAsc();
}