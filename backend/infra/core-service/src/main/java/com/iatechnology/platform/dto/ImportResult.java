package com.iatechnology.platform.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Bilan d'un import CSV : créations, mises à jour, lignes ignorées, avertissements et erreurs. */
@Getter
@Setter
@NoArgsConstructor
public class ImportResult {
    private String type;
    private int lignes;
    private int crees;
    private int misAJour;
    private int ignores;
    private List<String> avertissements = new ArrayList<>();
    private List<String> erreurs = new ArrayList<>();

    private static final int MAX_MESSAGES = 60;

    public void warn(String message) {
        if (avertissements.size() < MAX_MESSAGES) avertissements.add(message);
    }

    public void error(String message) {
        ignores++;
        if (erreurs.size() < MAX_MESSAGES) erreurs.add(message);
    }
}
