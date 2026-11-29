package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Set;

/**
 * Doctorant ou étudiant en mastère (même structure, cahier des charges F4 / F6).
 * "sujet" = sujet de thèse ou de mémoire ; "encadrantIds" = directeurs de thèse ou encadrants.
 * Le CIN : null = inchangé, chaîne vide = effacer.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EtudiantDTO {
    private Long id;
    private String nom;
    private String prenom;
    private String email;
    private String photo;
    private String cin;
    private Long etablissementId;
    private Integer anneePremiereInscription;
    private LocalDate dateSoutenance;
    private String mention;
    private String statut;           // EN_COURS | SOUTENU | DIPLOME | ABANDON
    private Long axeId;
    private String sujet;
    private String promotion;        // mastère uniquement
    private Set<Long> encadrantIds;
}
