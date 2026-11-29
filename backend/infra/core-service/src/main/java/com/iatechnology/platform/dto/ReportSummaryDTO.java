package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tableau récapitulatif du rapport d'activité pour une année N (spec B §3).
 * Aucun total n'est saisi à la main : tout est calculé depuis la base et ReglesRapport.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportSummaryDTO {

    private int annee;

    @Builder.Default
    private Map<String, String> reglesAppliquees = new LinkedHashMap<>();

    /** Rubriques ordonnées (I..IV) avec numérotation romaine générée dynamiquement. */
    @Builder.Default
    private List<RubriqueRecap> rubriques = new ArrayList<>();

    // I. Ressources humaines
    private long corpsA;
    private long corpsB;
    private long doctorants;
    private long masteriens;
    private long cadres;

    // II. Production scientifique
    private long publicationsImpactees;
    private long ouvrages;
    private long articlesEtChapitres;
    private long brevets;
    private long obtentionsVegetales;
    private long habilitations;
    private long thesesSoutenues;
    private long mastersSoutenus;

    // III. Ouverture
    private long seminaires;
    private long conventionsSocioEco;
    private long cooperationInternationale;

    // IV. Reliquat du budget
    @Builder.Default
    private BigDecimal reliquatBudget = BigDecimal.ZERO;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RubriqueRecap {
        /** Numéro romain généré dynamiquement (I, II, III, IV). */
        private String numero;
        private String titre;
        @Builder.Default
        private List<LigneRecap> lignes = new ArrayList<>();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LigneRecap {
        private String libelle;
        private String valeur;
    }
}
