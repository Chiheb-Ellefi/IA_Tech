package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Thèse de doctorat soutenue (cahier des charges F13). Le lien vers le doctorant est facultatif :
 * le rapport 2025 ne donne pas le nom du doctorant, seulement le titre, le sujet et l'encadrant.
 * Entité partagée avec le module « rapport d'activité ».
 */
@Entity
@Table(name = "theses")
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class These {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String titre;

    @Column(name = "annee_soutenance")
    private Integer anneeSoutenance;

    @Column(name = "annee_premiere_inscription")
    private Integer anneePremiereInscription;

    @Column(columnDefinition = "TEXT")
    private String sujet;

    @Column(length = 40)
    private String mention;

    @Column(name = "date_soutenance")
    private LocalDate dateSoutenance;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "these_encadrant",
               joinColumns = @JoinColumn(name = "these_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Set<Chercheur> encadrants = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctorant_id")
    @JsonIgnoreProperties({"directeurs", "axe"})
    private Doctorant doctorant;
}
