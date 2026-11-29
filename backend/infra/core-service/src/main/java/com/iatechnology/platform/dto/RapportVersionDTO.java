package com.iatechnology.platform.dto;

import com.iatechnology.platform.entity.RapportGenere.FormatRapport;
import com.iatechnology.platform.entity.RapportGenere.NatureRapport;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RapportVersionDTO {
    private Long id;
    private Integer annee;
    private Integer version;
    private NatureRapport nature;
    private FormatRapport format;
    private String nomFichier;
    private Long taille;
    private String sha256;
    private boolean avecCin;
    private String generePar;
    private LocalDateTime genereLe;
}
