package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Ligne de la liste ADMIN de tous les membres (le CIN n'y figure que pour l'administrateur). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembreAdminView {
    private String type;        // ENSEIGNANT_CHERCHEUR | CADRE_ASSISTANT | DOCTORANT | MASTERIEN
    private Long id;
    private String nom;
    private String prenom;
    private String cin;
    private String grade;
    private String corps;
    private String statut;
    private String etablissement;
    private String universite;
    private String email;
}
