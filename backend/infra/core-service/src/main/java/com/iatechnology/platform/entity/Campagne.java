package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Campagne de rapport d'activité : une par année civile.
 * Cycle : PREPARATION → SAISIE_OUVERTE → REVUE → CLOTUREE.
 * L'arrêté du budget est par défaut le 31 octobre de l'année.
 */
@Entity
@Table(name = "campagnes_rapport", uniqueConstraints = @UniqueConstraint(columnNames = "annee"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Campagne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    private Integer annee;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    @Builder.Default
    private StatutCampagne statut = StatutCampagne.PREPARATION;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_echeance")
    private LocalDate dateEcheance;

    /** Arrêté du budget : défaut = 31 octobre de l'année. */
    @Column(name = "date_arrete_budget")
    private LocalDate dateArreteBudget;

    @Column(name = "cree_par", length = 120)
    private String creePar;

    @Column(name = "cree_le")
    private LocalDateTime creeLe;

    @PrePersist
    void prePersist() {
        if (creeLe == null) creeLe = LocalDateTime.now();
        if (dateArreteBudget == null && annee != null) {
            dateArreteBudget = LocalDate.of(annee, 10, 31);
        }
    }
}
