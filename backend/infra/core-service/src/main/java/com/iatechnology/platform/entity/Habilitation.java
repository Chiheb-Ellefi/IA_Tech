package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

/**
 * Habilitation Universitaire ou agrégation (spec B §II Production scientifique).
 * Colonnes rapport : Titre | Titulaire | Année | Encadreur.
 * Les deux liens vers Chercheur sont facultatifs (membres externes possibles).
 */
@Entity
@Table(name = "habilitations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Habilitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String titre;

    /** Titulaire membre du labo (facultatif si externe). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "titulaire_id")
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Chercheur titulaire;

    /** Nom textuel si titulaire externe (hors labo). */
    @Column(name = "titulaire_nom", length = 200)
    private String titulaireNom;

    private Integer annee;

    @Column(length = 200)
    private String universite;

    /** Encadreur membre du labo (facultatif). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encadreur_id")
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Chercheur encadreur;

    /** Nom textuel si encadreur externe. */
    @Column(name = "encadreur_nom", length = 200)
    private String encadreurNom;
}
