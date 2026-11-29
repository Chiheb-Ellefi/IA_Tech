package com.iatechnology.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "rapports_generes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RapportGenere {

    public enum NatureRapport {
        PROVISOIRE,
        FINALE
    }

    public enum FormatRapport {
        DOCX,
        PDF,
        XLSX,
        ZIP
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "campagne_id", nullable = false)
    private Campagne campagne;

    @Column(nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NatureRapport nature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FormatRapport format;

    @Column(nullable = false, length = 255)
    private String nomFichier;

    @Column(nullable = false, length = 500)
    private String cheminFichier;

    @Column(nullable = false)
    private Long taille;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false)
    private boolean avecCin;

    @Column(columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(nullable = false, length = 120)
    private String generePar;

    @Column(nullable = false, updatable = false)
    private LocalDateTime genereLe;

    @PrePersist
    public void prePersist() {
        if (genereLe == null) genereLe = LocalDateTime.now();
    }
}
