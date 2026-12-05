package com.iatechnology.platform.dto;

import com.iatechnology.platform.entity.Publication.TypePublication;
import lombok.*;

import java.time.LocalDate;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicationDTO {

    private Long id;
    private String titre;
    private String resume;
    private Boolean resumeGenere;
    private LocalDate datePublication;
    private TypePublication type;
    /** BROUILLON, SOUMIS ou PUBLIE ; absent = inchangé (publié à la création). */
    private String statut;
    private String doi;
    private Integer citations;
    private String fichierUrl;
    private Long documentId;
    private String motsCles;

    // ─── cahier des charges §3.7 / F7 ───
    private String venue;
    private Integer annee;
    private String indexation;       // WOS | SCOPUS | AUTRES | AUCUNE
    private Boolean estImpactee;
    private String classement;
    private String sourceClassement;
    private String editeur;
    private String auteursTexte;
    private Long domaineId;
    private String domaineNom;
    private Set<Long> chercheurIds;
    private java.util.List<String> recommendedIds;
    private java.util.List<String> extractedKeywords;
}
