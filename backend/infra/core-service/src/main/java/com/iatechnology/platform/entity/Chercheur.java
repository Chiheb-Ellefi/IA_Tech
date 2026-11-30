package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.iatechnology.platform.security.CinAttributeConverter;
import com.iatechnology.platform.security.CinCrypto;
import com.iatechnology.platform.util.GradeCorps;

/**
 * Entité représentant un chercheur scientifique.
 */
@Entity
@Table(name = "chercheurs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Chercheur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String nom;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String prenom;

    // Facultatif : les membres importés du rapport d'activité n'ont pas d'e-mail.
    // (unique : plusieurs NULL sont autorisés, mais jamais deux fois la même adresse)
    @Email
    @Column(unique = true, length = 120)
    private String email;

    @Column(length = 20)
    private String telephone;

    @Column(length = 150)
    private String specialite;

    @Column(length = 500)
    private String photo;

    // Donnée personnelle : jamais exposée par l'API publique.
    @JsonIgnore
    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Column(columnDefinition = "TEXT")
    private String biographie;

    // ─── Champs du cahier des charges (§3.3, F3, F5) ────────────────────────
    @Column(length = 150)
    private String grade;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    @Builder.Default
    private CategorieMembre categorie = CategorieMembre.ENSEIGNANT_CHERCHEUR;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    @Builder.Default
    private StatutMembre statut = StatutMembre.ACTIF;

    @Column(length = 50)
    private String bureau;

    @Column(length = 30)
    private String orcid;

    @Column(name = "google_scholar_url", length = 300)
    private String googleScholarUrl;

    @Column(name = "researchgate_url", length = 300)
    private String researchGateUrl;

    @Column(name = "linkedin_url", length = 300)
    private String linkedinUrl;

    @Column(name = "date_entree")
    private LocalDate dateEntree;

    @Column(name = "date_sortie")
    private LocalDate dateSortie;

    /** Directeur du laboratoire (un seul à la fois) : alimente la page personnelle du directeur (§3.2). */
    @Column(name = "est_directeur", nullable = false)
    @Builder.Default
    private boolean directeur = false;

    /** « Mot du directeur » (texte riche). */
    @Column(name = "mot_directeur", columnDefinition = "TEXT")
    private String motDirecteur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etablissement_id")
    private Etablissement etablissement;

    /** N° CIN : chiffré en base, jamais sérialisé (cahier des charges F3 et §18). */
    @JsonIgnore
    @Convert(converter = CinAttributeConverter.class)
    @Column(name = "cin_chiffre", length = 200)
    private String cin;

    /** Empreinte HMAC du CIN : contrainte d'unicité et recherche sans stocker la valeur en clair. */
    @JsonIgnore
    @Column(name = "cin_hash", length = 64, unique = true)
    private String cinHash;

    /** Corps A ou B, calculé à partir du grade (jamais saisi). */
    @JsonProperty("corps")
    public String getCorps() {
        return categorie == CategorieMembre.ENSEIGNANT_CHERCHEUR ? GradeCorps.corpsOf(grade) : null;
    }

    @PrePersist
    @PreUpdate
    void syncCinHash() {
        this.cinHash = CinCrypto.hash(this.cin);
    }

    /**
     * Relation ManyToMany avec les domaines.
     * Table de jointure : chercheur_domaine
     */
    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(name = "chercheur_domaine",
               joinColumns = @JoinColumn(name = "chercheur_id"),
               inverseJoinColumns = @JoinColumn(name = "domaine_id"))
    @Builder.Default
    @JsonIgnoreProperties({"chercheurs", "publications"})
    private Set<Domaine> domaines = new HashSet<>();

    /**
     * Relation ManyToMany inverse avec les publications.
     */
    @ManyToMany(mappedBy = "chercheurs", fetch = FetchType.LAZY)
    @Builder.Default
    @JsonIgnoreProperties({"chercheurs", "domaine"})
    @com.fasterxml.jackson.databind.annotation.JsonSerialize(converter = PublishedOnly.class)
    private Set<Publication> publications = new HashSet<>();
}
