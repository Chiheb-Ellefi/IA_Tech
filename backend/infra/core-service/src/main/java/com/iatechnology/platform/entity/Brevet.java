package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

/**
 * Brevet déposé ou obtenu par le laboratoire (spec B §II Production scientifique).
 * Colonnes rapport : Type | Année | Référence.
 */
@Entity
@Table(name = "brevets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Brevet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private String type;

    private Integer annee;

    @Column(length = 200)
    private String reference;

    @Column(columnDefinition = "TEXT")
    private String description;
}
