package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

/**
 * Identité du laboratoire (F1 du rapport DGRS).
 * Singleton : un seul enregistrement par base (id=1).
 * Pré-rempli au démarrage : Université de Tunis El Manar, code LR16ES06.
 * Le chef LR/UR est déduit du chercheur dont directeur=true.
 */
@Entity
@Table(name = "structure_identite")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class StructureIdentite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 250)
    private String universite;

    @Column(length = 250)
    private String etablissement;

    /** Dénomination officielle LR ou UR. */
    @Column(name = "denomination_lr", length = 250)
    private String denominationLR;

    /** Code de la structure attribué par le DGRS (ex. LR16ES06). */
    @Column(name = "code_structure", length = 50)
    private String codeStructure;

    /**
     * Chef LR/UR : lié au chercheur dont directeur=true (facultatif).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chef_id")
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Chercheur chef;

    /**
     * Surcharge manuelle (nom/prénom) si nécessaire.
     */
    @Column(name = "chef_nom_manuel", length = 150)
    private String chefNomManuel;

    @Column(length = 100)
    private String grade;

    @Column(name = "fonction_administrative", length = 150)
    private String fonctionAdministrative;

    @Column(length = 30)
    private String tel;

    @Column(length = 30)
    private String fax;

    @Column(length = 150)
    private String email;

    @Column(name = "site_web", length = 300)
    private String siteWeb;
}
