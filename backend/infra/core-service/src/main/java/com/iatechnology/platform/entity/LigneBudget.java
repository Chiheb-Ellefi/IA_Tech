package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Ligne budgétaire d'une campagne (tableau arrêté au 31 octobre).
 * Reliquat = creditsDisponibles − creditsEngages (calculé, jamais stocké).
 * Une ligne par rubrique par campagne.
 */
@Entity
@Table(name = "lignes_budget",
       uniqueConstraints = @UniqueConstraint(columnNames = {"campagne_id", "rubrique"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class LigneBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campagne_id", nullable = false)
    @JsonIgnoreProperties("*")
    private Campagne campagne;

    @Enumerated(EnumType.STRING)
    @Column(length = 40, nullable = false)
    private RubriqueBudget rubrique;

    @Column(name = "credits_disponibles", precision = 15, scale = 3)
    private BigDecimal creditsDisponibles;

    @Column(name = "credits_engages", precision = 15, scale = 3)
    private BigDecimal creditsEngages;

    /** Reliquat calculé : disponibles − engagés. */
    @Transient
    public BigDecimal getReliquat() {
        if (creditsDisponibles == null) return creditsEngages == null ? BigDecimal.ZERO : creditsEngages.negate();
        if (creditsEngages == null) return creditsDisponibles;
        return creditsDisponibles.subtract(creditsEngages);
    }
}
