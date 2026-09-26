package com.spoonconsulting.lms.entity.view;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

// Une ligne de la vue v_reference_data (lecture seule)
@Getter
@Entity
@Immutable
@Table(name = "v_reference_data")
public class ReferenceDataView {

    @Id
    @Column(name = "row_key", columnDefinition = "text")
    private String rowKey;

    @Column(name = "ref_type", columnDefinition = "text")
    private String refType;

    @Column(name = "ref_id")
    private Short refId;

    private String code;

    private String label;
}