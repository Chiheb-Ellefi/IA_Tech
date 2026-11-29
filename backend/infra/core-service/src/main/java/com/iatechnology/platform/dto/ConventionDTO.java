package com.iatechnology.platform.dto;

import com.iatechnology.platform.entity.TypeConvention;
import lombok.Data;

/** DTO pour création/modification d'une convention. */
@Data
public class ConventionDTO {

    private Integer annee;
    private String reference;
    private TypeConvention type;
    private String partenaire;
    private String objet;
}
