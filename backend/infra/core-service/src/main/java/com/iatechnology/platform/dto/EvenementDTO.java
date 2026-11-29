package com.iatechnology.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvenementDTO {
    private Long id;
    private String titre;
    private String type;             // CONFERENCE | JOURNEE_RECHERCHE | SEMINAIRE | ATELIER
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private Integer annee;
    private String lieu;
    private String description;
    private String programme;
    private String programmeUrl;
    private String intervenants;
    private Boolean organiseParLabo;
    private String organisateurs;
    /** Galerie complète, dans l'ordre d'affichage : remplace la galerie existante. */
    private List<PhotoDTO> photos;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PhotoDTO {
        private String url;
        private String legende;
    }
}
