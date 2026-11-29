package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Textes libres du rapport (F2) : historique, thématiques, bilan global.
 * Un seul enregistrement par campagne.
 * Contrainte ≤ 500 caractères sur historique et bilanGlobal (spec B §F2).
 */
@Entity
@Table(name = "textes_rapport", uniqueConstraints = @UniqueConstraint(columnNames = "campagne_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class TexteRapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campagne_id", nullable = false)
    @JsonIgnoreProperties("*")
    private Campagne campagne;

    /** Historique du laboratoire. Limité à 500 caractères (spec §F2). */
    @Size(max = 500, message = "L'historique ne doit pas dépasser 500 caractères")
    @Column(columnDefinition = "TEXT")
    private String historique;

    /** Thématiques essentielles (depuis les axes de recherche, modifiable). */
    @Column(columnDefinition = "TEXT")
    private String thematiques;

    /** Bilan global proposé automatiquement, modifiable. Limité à 500 caractères. */
    @Size(max = 500, message = "Le bilan global ne doit pas dépasser 500 caractères")
    @Column(name = "bilan_global", columnDefinition = "TEXT")
    private String bilanGlobal;
}
