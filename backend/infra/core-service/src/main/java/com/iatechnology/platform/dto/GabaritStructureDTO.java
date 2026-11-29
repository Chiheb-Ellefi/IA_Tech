package com.iatechnology.platform.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

/** Structure JSON d'un GabaritRapport (« Modèle 2025 »). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GabaritStructureDTO {

    private String nomModele;
    @Builder.Default
    private List<String> enTeteFixe = new ArrayList<>();
    @Builder.Default
    private List<SectionGabarit> sections = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SectionGabarit {
        private String code;
        private String titre;
        private String type; // IDENTITE, RESUME, RECAPITULATIF, TABLEAUX_DETAILLES
        @Builder.Default
        private List<String> textesFixes = new ArrayList<>();
        @Builder.Default
        private List<TableauGabarit> tableaux = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TableauGabarit {
        private String code;
        private String titre;
        @Builder.Default
        private List<String> colonnes = new ArrayList<>();
        private String totalPrefix;
        private boolean surligneJaune;
    }
}
