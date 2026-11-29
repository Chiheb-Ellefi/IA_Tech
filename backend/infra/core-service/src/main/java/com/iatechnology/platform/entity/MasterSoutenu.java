package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/** Mastère de recherche soutenu (cahier des charges F14). Lien vers l'étudiant facultatif (cf. These). */
@Entity
@Table(name = "masters_soutenus")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class MasterSoutenu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String sujet;

    @Column(name = "annee_soutenance")
    private Integer anneeSoutenance;

    @Column(name = "annee_premiere_inscription")
    private Integer anneePremiereInscription;

    @Column(length = 40)
    private String mention;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "master_soutenu_encadrant",
               joinColumns = @JoinColumn(name = "master_soutenu_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Set<Chercheur> encadrants = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etudiant_id")
    @JsonIgnoreProperties({"encadrants", "axe"})
    private Masterien etudiant;
}
