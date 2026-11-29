package com.iatechnology.platform.dto;

import lombok.Data;

import java.util.List;

/** DTO pour création/modification d'un mastère soutenu (F14 — Binôme B). */
@Data
public class MasterSoutenuDTO {

    private String sujet;
    private Integer anneeSoutenance;
    private Integer anneePremiereInscription;
    private String mention;
    private List<Long> encadrantIds;
    /** Facultatif : id de l'étudiant correspondant. */
    private Long etudiantId;
}
