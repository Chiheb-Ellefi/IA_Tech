package com.iatechnology.platform.dto;

import lombok.Data;

/** DTO pour création/modification du texte du rapport (F2). */
@Data
public class TexteRapportDTO {

    private Long campagneId;
    private String historique;
    private String thematiques;
    private String bilanGlobal;
}
