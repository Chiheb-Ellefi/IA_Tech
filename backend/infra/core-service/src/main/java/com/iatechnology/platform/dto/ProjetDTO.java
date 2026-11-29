package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification d'un projet. */
@Data
public class ProjetDTO {

    private String intitule;
    private String coordinateur;
    private Integer annee;
    private String partenaire;
}
