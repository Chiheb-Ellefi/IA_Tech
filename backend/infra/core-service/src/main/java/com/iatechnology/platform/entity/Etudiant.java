package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.iatechnology.platform.security.CinAttributeConverter;
import com.iatechnology.platform.security.CinCrypto;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Champs communs aux doctorants et aux étudiants en mastère (cahier des charges §3.4, §3.5, F4, F6).
 * Le CIN est chiffré en base, et JAMAIS sérialisé (API publique comprise) ; l'e-mail non plus.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class Etudiant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String nom;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String prenom;

    @JsonIgnore
    @Column(length = 120)
    private String email;

    @Column(length = 500)
    private String photo;

    @JsonIgnore
    @Convert(converter = CinAttributeConverter.class)
    @Column(name = "cin_chiffre", length = 200)
    private String cin;

    @JsonIgnore
    @Column(name = "cin_hash", length = 64, unique = true)
    private String cinHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etablissement_id")
    private Etablissement etablissement;

    @Column(name = "annee_premiere_inscription")
    private Integer anneePremiereInscription;

    @Column(name = "date_soutenance")
    private LocalDate dateSoutenance;

    @Column(length = 40)
    private String mention;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private StatutEtudiant statut = StatutEtudiant.EN_COURS;

    /** Axe de recherche (domaine) principal. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "axe_id")
    @JsonIgnoreProperties({"chercheurs", "publications"})
    private Domaine axe;

    @PrePersist
    @PreUpdate
    void syncCinHash() {
        this.cinHash = CinCrypto.hash(this.cin);
    }
}
