package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Événement scientifique (cahier des charges §3.8) : journée de recherche, séminaire, conférence, atelier.
 * Le statut (à venir / en cours / terminé) est calculé à partir des dates : l'archivage est donc
 * automatique. Quand seule l'année est connue (données importées), on se rabat sur « annee ».
 */
@Entity
@Table(name = "evenements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 300)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    private TypeEvenement type;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    /** Année de référence (déduite de la date de début quand elle existe). */
    private Integer annee;

    @Column(length = 200)
    private String lieu;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Programme scientifique (texte). */
    @Column(columnDefinition = "TEXT")
    private String programme;

    @Column(name = "programme_url", length = 500)
    private String programmeUrl;

    /** Intervenants invités : nom, affiliation, titre de l'intervention (texte libre). */
    @Column(columnDefinition = "TEXT")
    private String intervenants;

    @Column(name = "organise_par_labo", nullable = false)
    @Builder.Default
    private boolean organiseParLabo = true;

    @Column(length = 300)
    private String organisateurs;

    @OneToMany(mappedBy = "evenement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("ordre ASC")
    @Builder.Default
    private List<PhotoEvenement> photos = new ArrayList<>();

    @JsonProperty("statut")
    public StatutEvenement getStatut() {
        LocalDate today = LocalDate.now();
        if (dateDebut != null) {
            LocalDate end = dateFin != null ? dateFin : dateDebut;
            if (today.isBefore(dateDebut)) return StatutEvenement.A_VENIR;
            if (today.isAfter(end)) return StatutEvenement.TERMINE;
            return StatutEvenement.EN_COURS;
        }
        if (annee != null && annee < today.getYear()) return StatutEvenement.TERMINE;
        return StatutEvenement.A_VENIR;
    }
}
