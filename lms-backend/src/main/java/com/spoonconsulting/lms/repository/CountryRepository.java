package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CountryRepository extends JpaRepository<Country, Long> {

    // Tous les pays, triés par nom
    List<Country> findAllByOrderByNameAsc();

    // Un pays à partir de son nom (ex : "Mauritius" venant de Salesforce), majuscules ignorées
    Optional<Country> findByNameIgnoreCase(String name);
}