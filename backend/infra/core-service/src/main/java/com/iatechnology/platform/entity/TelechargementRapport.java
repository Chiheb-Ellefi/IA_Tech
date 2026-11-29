package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "telechargements_rapport")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelechargementRapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "rapport_genere_id", nullable = false)
    private RapportGenere rapportGenere;

    @Column(nullable = false, length = 120)
    private String utilisateur;

    @Column(nullable = false, length = 16)
    private String format;

    @Column(nullable = false, updatable = false)
    private LocalDateTime telechargeLe;

    @Column(length = 64)
    private String ip;

    @PrePersist
    public void prePersist() {
        if (telechargeLe == null) telechargeLe = LocalDateTime.now();
    }
}
