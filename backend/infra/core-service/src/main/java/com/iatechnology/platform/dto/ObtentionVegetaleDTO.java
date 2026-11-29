package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification d'une obtention végétale. */
@Data
public class ObtentionVegetaleDTO {

    private String titre;
    private Integer annee;
    private String reference;
}
