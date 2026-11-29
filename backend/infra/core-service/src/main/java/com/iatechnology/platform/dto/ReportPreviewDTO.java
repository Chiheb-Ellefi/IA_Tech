package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Aperçu JSON structuré du rapport d'activité dans l'ordre exact de docs/B_spec.md.
 * La numérotation des sections et sous-tableaux est générée dynamiquement depuis leur ordre.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportPreviewDTO {

    private int annee;
    private boolean withCin;

    @Builder.Default
    private List<String> enTeteFixe = new ArrayList<>();

    @Builder.Default
    private List<SectionPreview> sections = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SectionPreview {
        /** Numéro généré dynamiquement depuis l'ordre (ex. "1", "2", "3", "4"). */
        private String numero;
        private String titre;
        private String type; // IDENTITE, RESUME, RECAPITULATIF, TABLEAUX_DETAILLES
        private Object contenu;
        @Builder.Default
        private List<TableauDetaille> tableaux = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableauDetaille {
        /** Numéro généré dynamiquement (ex. "4.1", "4.2", ...). */
        private String numero;
        private String code;
        private String titre;
        @Builder.Default
        private List<String> colonnes = new ArrayList<>();
        @Builder.Default
        private List<Map<String, Object>> lignes = new ArrayList<>();
        private int total;
        private String totalPhrase;
        @Builder.Default
        private boolean surligneJaune = true;
    }
}
