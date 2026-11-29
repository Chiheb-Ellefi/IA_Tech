package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Projet de recherche ou de coopération (spec B §Projets).
 * Import CSV : intitule;coordinateur;annee;partenaire
 * Paramétrable : ReglesRapport.projets_cooperation_internationale détermine
 * si ces projets comptent dans la rubrique « coopération internationale ».
 */
@Entity
@Table(name = "projets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String intitule;

    @Column(length = 200)
    private String coordinateur;

    private Integer annee;

    @Column(length = 300)
    private String partenaire;
}
