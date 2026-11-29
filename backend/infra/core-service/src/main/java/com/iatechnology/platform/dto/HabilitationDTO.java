package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification d'une habilitation universitaire. */
@Data
public class HabilitationDTO {

    private String titre;
    /** Id du titulaire (Chercheur, facultatif). */
    private Long titulaireId;
    /** Nom textuel si le titulaire est externe. */
    private String titulaireNom;
    private Integer annee;
    private String universite;
    /** Id de l'encadreur (Chercheur, facultatif). */
    private Long encadreurId;
    /** Nom textuel si l'encadreur est externe. */
    private String encadreurNom;
}
