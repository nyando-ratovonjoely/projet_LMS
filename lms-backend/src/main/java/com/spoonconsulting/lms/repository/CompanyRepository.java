package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    // Une entreprise a-t-elle déjà cet email ? (création, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCase(String email);

    // Une AUTRE entreprise a-t-elle déjà cet email ? (modification, sans tenir compte des majuscules)
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    // Une AUTRE entreprise a-t-elle déjà cet identifiant fiscal (même type, même valeur) ?
    // Valeur comparée sans espaces et en majuscules (comme l'index V10) ;
    // companyId = null en création (toutes les entreprises comptent)
    @Query("SELECT COUNT(t) > 0 FROM CompanyTaxId t "
            + "WHERE t.taxIdTypeId = :typeId "
            + "AND UPPER(REPLACE(t.value, ' ', '')) = :normalizedValue "
            + "AND (:companyId IS NULL OR t.company.id <> :companyId)")
    boolean existsTaxIdUsedByAnotherCompany(@Param("typeId") Long typeId,
                                            @Param("normalizedValue") String normalizedValue,
                                            @Param("companyId") Long companyId);
}