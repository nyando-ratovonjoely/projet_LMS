package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    // L'admin qui a cet email (sans tenir compte des majuscules)
    Optional<Admin> findByEmailIgnoreCase(String email);

    // Un admin a-t-il déjà cet email ? (sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);
}
