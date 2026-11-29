package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification de l'identité de la structure (F1). */
@Data
public class StructureIdentiteDTO {

    private String universite;
    private String etablissement;
    private String denominationLR;
    private String codeStructure;
    private String chefNomManuel;
    private String grade;
    private String fonctionAdministrative;
    private String tel;
    private String fax;
    private String email;
    private String siteWeb;
}
