package com.iatechnology.platform.dto;

import com.iatechnology.platform.entity.StatutCampagne;
import lombok.Data;

/** DTO pour création/modification d'une campagne de rapport. */
@Data
public class CampagneDTO {

    private Integer annee;
    private StatutCampagne statut;
    /** Format ISO : yyyy-MM-dd */
    private String dateDebut;
    private String dateEcheance;
    private String dateArreteBudget;
}
