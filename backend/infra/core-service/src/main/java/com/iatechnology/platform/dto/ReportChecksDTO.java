package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Résultat des contrôles avant génération (spec B §Contrôles avant génération).
 * - Bloquants : empêchent la génération finale (canGenerateFinal = false).
 * - Avertissements : n'empêchent pas la version provisoire.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportChecksDTO {

    private int annee;
    private boolean canGenerateFinal;
    private int bloquantCount;
    private int avertissementCount;

    @Builder.Default
    private List<CheckItem> bloquants = new ArrayList<>();

    @Builder.Default
    private List<CheckItem> avertissements = new ArrayList<>();

    public enum Severite {
        BLOQUANT,
        AVERTISSEMENT
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckItem {
        private String code;
        private Severite severite;
        private String rubrique;
        private String message;
        private String entite;
        private Long entiteId;
    }
}
