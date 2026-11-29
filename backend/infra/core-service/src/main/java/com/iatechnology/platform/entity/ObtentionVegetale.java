package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

/**
 * Obtention végétale (spec B §II Production scientifique).
 * Colonnes rapport : Titre | Année | Référence.
 */
@Entity
@Table(name = "obtentions_vegetales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ObtentionVegetale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String titre;

    private Integer annee;

    @Column(length = 200)
    private String reference;
}
