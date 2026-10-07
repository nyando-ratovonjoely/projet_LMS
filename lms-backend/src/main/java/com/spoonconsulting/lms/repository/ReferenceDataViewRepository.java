package com.spoonconsulting.lms.repository;

import com.spoonconsulting.lms.entity.view.ReferenceDataView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReferenceDataViewRepository extends JpaRepository<ReferenceDataView, String> {

    // Toutes les lignes, triées par liste puis par id
    List<ReferenceDataView> findAllByOrderByRefTypeAscRefIdAsc();

    // Une valeur précise, ex : ("actionTypes", "CREATE")
    Optional<ReferenceDataView> findByRefTypeAndCode(String refType, String code);

    // Une valeur précise par son id, ex : ("lessonTypes", 1)
    Optional<ReferenceDataView> findByRefTypeAndRefId(String refType, Short refId);
}