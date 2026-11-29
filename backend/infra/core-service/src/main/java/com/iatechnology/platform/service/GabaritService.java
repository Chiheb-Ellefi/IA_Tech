package com.iatechnology.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iatechnology.platform.dto.GabaritStructureDTO;
import com.iatechnology.platform.dto.GabaritStructureDTO.SectionGabarit;
import com.iatechnology.platform.dto.GabaritStructureDTO.TableauGabarit;
import com.iatechnology.platform.entity.GabaritRapport;
import com.iatechnology.platform.repository.GabaritRapportRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gère les gabarits de rapport (dont « Modèle 2025 » créé automatiquement au démarrage).
 * Les numéros de rubriques sont générés dynamiquement depuis l'ordre des sections dans le gabarit.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GabaritService {

    public static final String CODE_MODELE_2025 = "MODELE_2025";

    private final GabaritRapportRepository gabaritRapportRepository;
    private final ObjectMapper objectMapper;

    @PostConstruct
    @Transactional
    public void initDefaultGabarit() {
        try {
            ensureModele2025();
        } catch (Exception e) {
            log.warn("Initialisation différée du gabarit Modèle 2025 : {}", e.getMessage());
        }
    }

    @Transactional
    public GabaritRapport ensureModele2025() {
        return gabaritRapportRepository.findByCode(CODE_MODELE_2025).orElseGet(() -> {
            try {
                String json = objectMapper.writeValueAsString(buildDefaultModele2025());
                GabaritRapport g = GabaritRapport.builder()
                        .code(CODE_MODELE_2025)
                        .nom("Modèle 2025")
                        .description("Gabarit DGRS du rapport d'activité annuel (modèle 2025).")
                        .actif(true)
                        .structureJson(json)
                        .build();
                return gabaritRapportRepository.save(g);
            } catch (Exception e) {
                throw new IllegalStateException("Impossible de sérialiser le gabarit Modèle 2025", e);
            }
        });
    }

    @Transactional(readOnly = true)
    public GabaritStructureDTO getActiveStructure() {
        GabaritRapport g = gabaritRapportRepository.findFirstByActifTrueOrderByIdAsc()
                .orElseGet(() -> gabaritRapportRepository.findByCode(CODE_MODELE_2025).orElse(null));
        if (g == null || g.getStructureJson() == null) {
            return buildDefaultModele2025();
        }
        try {
            return objectMapper.readValue(g.getStructureJson(), GabaritStructureDTO.class);
        } catch (Exception e) {
            log.warn("Lecture structureJson impossible, repli sur Modèle 2025 par défaut : {}", e.getMessage());
            return buildDefaultModele2025();
        }
    }

    public static GabaritStructureDTO buildDefaultModele2025() {
        List<String> enTete = List.of(
                "République Tunisienne",
                "Ministère de l'Enseignement Supérieur et de la Recherche Scientifique",
                "Direction Générale de la Recherche Scientifique",
                "Direction des Structures de Recherche"
        );

        SectionGabarit sec1 = SectionGabarit.builder()
                .code("IDENTITE")
                .titre("Identité de la structure (F1)")
                .type("IDENTITE")
                .textesFixes(enTete)
                .build();

        SectionGabarit sec2 = SectionGabarit.builder()
                .code("RESUME")
                .titre("Résumé (F2)")
                .type("RESUME")
                .build();

        SectionGabarit sec3 = SectionGabarit.builder()
                .code("RECAPITULATIF")
                .titre("Tableau récapitulatif")
                .type("RECAPITULATIF")
                .build();

        SectionGabarit sec4 = SectionGabarit.builder()
                .code("TABLEAUX_DETAILLES")
                .titre("Tableaux détaillés")
                .type("TABLEAUX_DETAILLES")
                .tableaux(List.of(
                        tbl("corps_a", "Enseignants-chercheurs Corps A",
                                List.of("Grade", "Nom et prénom", "N° CIN", "Établissement", "Université"),
                                "Nombre total des enseignants-chercheurs corps A", true),
                        tbl("corps_b", "Enseignants-chercheurs Corps B",
                                List.of("Grade", "Nom et prénom", "N° CIN", "Établissement", "Université"),
                                "Nombre total des enseignants-chercheurs corps B", true),
                        tbl("doctorants", "Doctorants",
                                List.of("Nom", "CIN", "Établissement", "Université"),
                                "Nombre total des doctorants", true),
                        tbl("cadres", "Cadres équivalents assistant",
                                List.of("Grade", "Nom et prénom", "N° CIN", "Établissement", "Université"),
                                "Nombre total des cadres équivalents assistant", true),
                        tbl("masteriens", "Étudiants en mastère de recherche",
                                List.of("Nom", "CIN", "Établissement", "Université"),
                                "Nombre total des étudiants en mastère de recherche", true),
                        tbl("publications_impactees", "Publications impactées",
                                List.of("Titre", "Titre du journal", "Année", "Indexation", "Auteurs"),
                                "Nombre total des publications impactées", true),
                        tbl("ouvrages_chapitres", "Ouvrages et Chapitres",
                                List.of("Titre", "Année", "Éditeur", "Édition", "Auteurs"),
                                "Nombre total des ouvrages et chapitres", true),
                        tbl("brevets", "Brevets",
                                List.of("Type", "Année", "Référence"),
                                "Nombre total des brevets", true),
                        tbl("obtentions_vegetales", "Obtentions végétales",
                                List.of("Titre", "Année", "Référence"),
                                "Nombre total des obtentions végétales", true),
                        tbl("habilitations", "Habilitations",
                                List.of("Titre", "Titulaire", "Année", "Encadreur"),
                                "Nombre total des habilitations", true),
                        tbl("theses_soutenues", "Thèses soutenues",
                                List.of("Titre", "Année", "Année de première inscription", "Sujet", "Encadrant"),
                                "Nombre total des thèses soutenues", true),
                        tbl("masters_soutenus", "Mastères soutenus",
                                List.of("Année", "Année de première inscription", "Sujet", "Encadrant"),
                                "Nombre total des mastères soutenus", true),
                        tbl("seminaires", "Séminaires/journées",
                                List.of("Titre", "Année", "Organisateurs", "Lieu"),
                                "Nombre total des séminaires/journées", true),
                        tbl("conventions", "Conventions",
                                List.of("Année", "Référence", "Type"),
                                "Nombre total des conventions", true),
                        tbl("projets", "Projets",
                                List.of("Intitulé", "Coordinateur"),
                                "Nombre total des projets", true),
                        tbl("budget", "Budget arrêté au 31 octobre",
                                List.of("Rubrique", "Crédits disponibles", "Crédits engagés", "Reliquat"),
                                "Nombre total des rubriques budgétaires", false)
                ))
                .build();

        return GabaritStructureDTO.builder()
                .nomModele("Modèle 2025")
                .enTeteFixe(enTete)
                .sections(List.of(sec1, sec2, sec3, sec4))
                .build();
    }

    private static TableauGabarit tbl(String code, String titre, List<String> cols, String totalPrefix, boolean yellow) {
        return TableauGabarit.builder()
                .code(code)
                .titre(titre)
                .colonnes(cols)
                .totalPrefix(totalPrefix)
                .surligneJaune(yellow)
                .build();
    }
}
