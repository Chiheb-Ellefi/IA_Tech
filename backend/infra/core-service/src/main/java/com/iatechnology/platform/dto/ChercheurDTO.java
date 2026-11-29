package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Set;

/**
 * Entrée (création / modification) et lecture ADMIN d'un chercheur. C'est le seul endroit où le CIN
 * est transporté : null = inchangé, chaîne vide = effacer.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChercheurDTO {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
    private String specialite;
    private String photo;
    private LocalDate dateNaissance;
    private String biographie;
    private Set<Long> domaineIds;

    private String grade;
    private String categorie;        // ENSEIGNANT_CHERCHEUR | CADRE_ASSISTANT
    private String statut;           // ACTIF | RETRAITE
    private String bureau;
    private String orcid;
    private String googleScholarUrl;
    private String researchGateUrl;
    private String linkedinUrl;
    private LocalDate dateEntree;
    private LocalDate dateSortie;
    private Boolean directeur;
    private String motDirecteur;
    private Long etablissementId;
    private String cin;
    private String corps;            // lecture seule (calculé)
}
