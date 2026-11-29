package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification d'un brevet. */
@Data
public class BrevetDTO {

    private String type;
    private Integer annee;
    private String reference;
    private String description;
}
