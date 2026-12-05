package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Entité représentant une publication scientifique.
 */
@Entity
@Table(name = "publications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Publication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 500)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String resume;

    /** Résumé rédigé par une IA puis relu (§30.3) : affiché avec l'étiquette « Résumé automatique (génératif) ». */
    @Column(name = "resume_genere")
    private Boolean resumeGenere;

    @Column(name = "date_publication")
    private LocalDate datePublication;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private TypePublication type;

    // ─── Champs du cahier des charges (§3.7, F7) ────────────────────────────
    /** Titre du journal ou de la conférence. */
    @Column(length = 500)
    private String venue;

    /** Année de publication (la date complète n'est pas toujours connue). */
    private Integer annee;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private IndexationPublication indexation;

    /** Comptée comme « publication impactée (JCR) » dans le rapport d'activité. */
    @Column(name = "est_impactee", nullable = false)
    @Builder.Default
    private boolean estImpactee = false;

    /** Classement de la venue : Q1 a Q4 (Scimago) ou CORE (A etoile, A, B, C). */
    @Column(length = 30)
    private String classement;

    @Column(name = "source_classement", length = 50)
    private String sourceClassement;

    @Column(length = 200)
    private String editeur;

    /** Liste d'auteurs telle que saisie (internes et externes), avant rattachement aux fiches membres. */
    @Column(name = "auteurs_texte", columnDefinition = "TEXT")
    private String auteursTexte;

    @Column(length = 200)
    private String doi;

    /** Nombre de citations, saisi manuellement (§3.3.2). */
    private Integer citations;

    @Column(name = "fichier_url", length = 500)
    private String fichierUrl;

    /** Identifiant du document indexé dans search-service (§28). */
    @Column(name = "document_id")
    private Long documentId;

    @Column(name = "mots_cles", length = 500)
    private String motsCles;

    /** Les lignes antérieures au workflow sont considérées comme publiées. */
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20) default 'PUBLIE'")
    @Builder.Default
    private StatutPublication statut = StatutPublication.PUBLIE;

    /** Nom volontairement sans « is » : cette méthode n'apparaît pas dans le JSON. */
    public boolean estPubliee() {
        return statut == null || statut == StatutPublication.PUBLIE;
    }

    @Transient
    private java.util.List<String> recommendedIds;

    /**
     * Relation ManyToOne vers le domaine de la publication.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "domaine_id")
    @JsonIgnoreProperties({"publications", "chercheurs"})
    private Domaine domaine;

    /**
     * Relation ManyToMany avec les chercheurs auteurs.
     * Table de jointure : publication_chercheur
     */
    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(name = "publication_chercheur",
               joinColumns = @JoinColumn(name = "publication_id"),
               inverseJoinColumns = @JoinColumn(name = "chercheur_id"))
    @Builder.Default
    @JsonIgnoreProperties({"publications", "domaines"})
    private Set<Chercheur> chercheurs = new HashSet<>();

    /**
     * Enum interne pour le type de publication.
     */
    public enum TypePublication {
        ARTICLE, THESE, RAPPORT, CONFERENCE, CONFERENCE_NATIONALE, CHAPITRE, OUVRAGE
    }
}
