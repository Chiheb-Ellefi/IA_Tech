package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "gabarits_rapport")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GabaritRapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String code;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(length = 500)
    private String description;

    @Builder.Default
    @Column(nullable = false)
    private boolean actif = true;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String structureJson;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creeLe;

    private LocalDateTime modifieLe;

    @PrePersist
    public void prePersist() {
        if (creeLe == null) creeLe = LocalDateTime.now();
        modifieLe = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        modifieLe = LocalDateTime.now();
    }
}
