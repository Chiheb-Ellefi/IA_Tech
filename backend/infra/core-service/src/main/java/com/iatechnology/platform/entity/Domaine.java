package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Entité représentant un domaine de recherche scientifique.
 */
@Entity
@Table(name = "domaines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Domaine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 150)
    private String nom;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "date_creation")
    private LocalDate dateCreation;

    /**
     * Relation ManyToMany inverse avec les chercheurs.
     */
    @ManyToMany(mappedBy = "domaines", fetch = FetchType.LAZY)
    @Builder.Default
    @JsonIgnoreProperties({"domaines", "publications"})
    private Set<Chercheur> chercheurs = new HashSet<>();

    /** Responsable(s) de l'axe (§3.6). */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "domaine_responsable",
               joinColumns = @JoinColumn(name = "domaine_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @Builder.Default
    @JsonIgnoreProperties({"domaines", "publications", "biographie", "motDirecteur"})
    private Set<Chercheur> responsables = new HashSet<>();

    /**
     * Relation OneToMany inverse avec les publications.
     */
    @OneToMany(mappedBy = "domaine", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    @JsonIgnoreProperties({"domaine", "chercheurs"})
    @com.fasterxml.jackson.databind.annotation.JsonSerialize(converter = PublishedOnly.class)
    private Set<Publication> publications = new HashSet<>();
}
