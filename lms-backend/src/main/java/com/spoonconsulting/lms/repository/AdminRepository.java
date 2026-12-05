package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    // L'admin qui a cet email (sans tenir compte des majuscules)
    Optional<Admin> findByEmailIgnoreCase(String email);

    // Un admin a-t-il déjà cet email ? (sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);

    // Règle de connexion : un admin avec cet email existe ET son statut actuel est ACTIVE
    // (utilisée à la connexion et à chaque requête, voir SecurityConfig)
    @Query(value = "SELECT EXISTS (SELECT 1 FROM admin a "
            + "JOIN v_admin_current_status s ON s.admin_id = a.id "
            + "WHERE LOWER(a.email) = LOWER(:email) AND s.status_code = 'ACTIVE')", nativeQuery = true)
    boolean isActiveAdmin(@Param("email") String email);
}
