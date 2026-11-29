package com.iatechnology.platform.dto;

import lombok.Data;

import java.util.List;

/** DTO pour création/modification d'une thèse soutenue (F13 — Binôme B). */
@Data
public class TheseDTO {

    private String titre;
    private Integer anneeSoutenance;
    private Integer anneePremiereInscription;
    private String sujet;
    private String mention;
    /** Format ISO : yyyy-MM-dd */
    private String dateSoutenance;
    private List<Long> encadrantIds;
    /** Facultatif : id du doctorant correspondant. */
    private Long doctorantId;
}
