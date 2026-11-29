package com.iatechnology.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

/**
 * Règles paramétrables pour le calcul du rapport (spec B §Règles paramétrables).
 * Table key-value simple. Clés prédéfinies :
 *   - publi_impactee_indexations          : défaut "WOS"
 *   - publi_articles_chapitres_inclut     : défaut "CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE"
 *   - doctorants_soutenus_comptabilises   : défaut "false"
 *   - projets_cooperation_internationale  : défaut "false"
 */
@Entity
@Table(name = "regles_rapport")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ReglesRapport {

    /** Clé de la règle (PK). Ex. "publi_impactee_indexations". */
    @Id
    @Column(length = 80)
    private String cle;

    /** Valeur courante de la règle. */
    @Column(nullable = false, length = 500)
    private String valeur;

    /** Valeur par défaut documentée. */
    @Column(name = "valeur_defaut", length = 500)
    private String valeurDefaut;

    /** Description lisible de la règle. */
    @Column(columnDefinition = "TEXT")
    private String description;
}
