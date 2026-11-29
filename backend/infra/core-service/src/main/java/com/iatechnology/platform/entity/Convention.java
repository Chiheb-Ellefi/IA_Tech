package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Convention socio-économique ou de coopération internationale (spec B §III Ouverture).
 * Import CSV : annee;reference;type;partenaire;objet
 */
@Entity
@Table(name = "conventions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Convention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Integer annee;

    @Column(length = 150)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, nullable = false)
    @Builder.Default
    private TypeConvention type = TypeConvention.SOCIO_ECONOMIQUE;

    @NotBlank
    @Column(length = 300, nullable = false)
    private String partenaire;

    @Column(columnDefinition = "TEXT")
    private String objet;
}
