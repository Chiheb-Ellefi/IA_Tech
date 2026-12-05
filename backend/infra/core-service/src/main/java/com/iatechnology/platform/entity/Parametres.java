package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.iatechnology.platform.security.CinAttributeConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Paramètres globaux du site (§4.3.6), une seule ligne (id = 1). */
@Entity
@Table(name = "parametres_site")
@Getter
@Setter
public class Parametres {

    @Id
    private Long id = 1L;

    @Column(length = 150) private String nomLabo;
    @Column(length = 500) private String description;
    @Column(length = 500) private String logoUrl;
    /** Couleur principale du thème, format #RRGGBB. */
    @Column(length = 7) private String couleurPrincipale;

    @Column(length = 150) private String seoTitre;
    @Column(length = 300) private String seoDescription;
    @Column(length = 300) private String seoMotsCles;

    @Column(length = 120) private String contactEmail;
    @Column(length = 40) private String contactTelephone;
    @Column(length = 300) private String contactAdresse;
    /** Une ligne par réseau : « Nom|https://… ». */
    @Column(columnDefinition = "TEXT") private String reseaux;

    @Column(length = 150) private String smtpHost;
    private Integer smtpPort;
    @Column(length = 150) private String smtpUtilisateur;
    /** Chiffré en base comme le CIN ; jamais renvoyé par l'API. */
    @JsonIgnore
    @Convert(converter = CinAttributeConverter.class)
    @Column(length = 500) private String smtpMotDePasse;
    @Column(length = 150) private String smtpExpediteur;
    private Boolean smtpStarttls;

    /** IA en ligne (Groq) autorisée pour les résumés de publications publiques (§23.3). Désactivée par défaut. */
    private Boolean iaExterneActive;
}
