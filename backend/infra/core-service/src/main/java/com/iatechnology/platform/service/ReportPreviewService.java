package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO.SectionPreview;
import com.iatechnology.platform.dto.ReportPreviewDTO.TableauDetaille;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Construit l'aperçu JSON complet (/api/admin/report/{year}/preview) dans l'ordre exact de docs/B_spec.md.
 * La numérotation des sections et sous-tableaux est générée dynamiquement depuis leur ordre.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReportPreviewService {

    private static final Comparator<Chercheur> CHERCHEUR_ALPHA = Comparator
            .comparing((Chercheur c) -> nullToEmpty(c.getNom()), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(c -> nullToEmpty(c.getPrenom()), String.CASE_INSENSITIVE_ORDER);

    private static final Comparator<Etudiant> ETUDIANT_ALPHA = Comparator
            .comparing((Etudiant e) -> nullToEmpty(e.getNom()), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(e -> nullToEmpty(e.getPrenom()), String.CASE_INSENSITIVE_ORDER);

    private final ReportDataService reportDataService;
    private final RecapService recapService;
    private final GabaritService gabaritService;
    private final DomaineRepository domaineRepository;
    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final PublicationRepository publicationRepository;
    private final BrevetRepository brevetRepository;
    private final ObtentionVegetaleRepository obtentionVegetaleRepository;
    private final HabilitationRepository habilitationRepository;
    private final TheseRepository theseRepository;
    private final MasterSoutenuRepository masterSoutenuRepository;
    private final EvenementRepository evenementRepository;
    private final ConventionRepository conventionRepository;
    private final ProjetRepository projetRepository;
    private final TexteRapportRepository texteRapportRepository;
    private final LigneBudgetRepository ligneBudgetRepository;

    public ReportPreviewDTO buildPreview(int annee, boolean withCin) {
        ReportSummaryDTO summary = recapService.computeSummary(annee);
        Map<String, String> regles = summary.getReglesAppliquees();
        Set<String> impacteeIndexations = RecapService.parseCsvSet(regles.get(RecapService.RULE_PUBLI_IMPACTEE_INDEXATIONS));
        boolean doctorantsSoutenusComptes = Boolean.parseBoolean(regles.get(RecapService.RULE_DOCTORANTS_SOUTENUS));

        com.iatechnology.platform.dto.GabaritStructureDTO gabarit = gabaritService != null
                ? gabaritService.getActiveStructure()
                : GabaritService.buildDefaultModele2025();

        List<String> enTeteFixe = gabarit.getEnTeteFixe();

        List<TableauDetaille> allTableaux = buildTableauxDetailles(annee, withCin, impacteeIndexations, doctorantsSoutenusComptes);
        Map<String, TableauDetaille> tableauxByCode = new LinkedHashMap<>();
        for (TableauDetaille t : allTableaux) {
            tableauxByCode.put(t.getCode(), t);
        }

        List<SectionPreview> sections = new ArrayList<>();
        for (com.iatechnology.platform.dto.GabaritStructureDTO.SectionGabarit secGab : gabarit.getSections()) {
            switch (secGab.getType()) {
                case "IDENTITE" -> sections.add(SectionPreview.builder()
                        .titre(secGab.getTitre())
                        .type("IDENTITE")
                        .contenu(buildIdentiteMap(reportDataService.getIdentite()))
                        .build());
                case "RESUME" -> sections.add(SectionPreview.builder()
                        .titre(secGab.getTitre())
                        .type("RESUME")
                        .contenu(buildResumeMap(annee, summary))
                        .build());
                case "RECAPITULATIF" -> sections.add(SectionPreview.builder()
                        .titre(secGab.getTitre())
                        .type("RECAPITULATIF")
                        .contenu(summary)
                        .build());
                case "TABLEAUX_DETAILLES" -> {
                    List<TableauDetaille> ordered = new ArrayList<>();
                    if (secGab.getTableaux() != null && !secGab.getTableaux().isEmpty()) {
                        for (com.iatechnology.platform.dto.GabaritStructureDTO.TableauGabarit tg : secGab.getTableaux()) {
                            TableauDetaille td = tableauxByCode.get(tg.getCode());
                            if (td != null) {
                                td.setSurligneJaune(tg.isSurligneJaune());
                                ordered.add(td);
                            }
                        }
                    } else {
                        ordered.addAll(allTableaux);
                    }
                    sections.add(SectionPreview.builder()
                            .titre(secGab.getTitre())
                            .type("TABLEAUX_DETAILLES")
                            .tableaux(ordered)
                            .build());
                }
            }
        }

        // Numérotation dynamique depuis l'ordre
        for (int i = 0; i < sections.size(); i++) {
            String secNum = String.valueOf(i + 1);
            SectionPreview sec = sections.get(i);
            sec.setNumero(secNum);
            List<TableauDetaille> sub = sec.getTableaux();
            for (int j = 0; j < sub.size(); j++) {
                sub.get(j).setNumero(secNum + "." + (j + 1));
            }
        }

        return ReportPreviewDTO.builder()
                .annee(annee)
                .withCin(withCin)
                .enTeteFixe(enTeteFixe)
                .sections(sections)
                .build();
    }

    private Map<String, Object> buildIdentiteMap(StructureIdentite id) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("universite", id.getUniversite());
        m.put("etablissement", id.getEtablissement());
        m.put("denominationLR", id.getDenominationLR());
        m.put("codeStructure", id.getCodeStructure());
        String chefNom = id.getChefNomManuel();
        if ((chefNom == null || chefNom.isBlank()) && id.getChef() != null) {
            chefNom = id.getChef().getPrenom() + " " + id.getChef().getNom();
        }
        m.put("chefLR", chefNom);
        m.put("grade", id.getGrade());
        m.put("fonctionAdministrative", id.getFonctionAdministrative());
        m.put("tel", id.getTel());
        m.put("fax", id.getFax());
        m.put("email", id.getEmail());
        m.put("siteWeb", id.getSiteWeb());
        return m;
    }

    private Map<String, Object> buildResumeMap(int annee, ReportSummaryDTO summary) {
        TexteRapport texte = texteRapportRepository.findByCampagneAnnee(annee).orElse(null);
        String defaultThemes = domaineRepository.findAll().stream()
                .map(Domaine::getNom)
                .collect(Collectors.joining("; "));
        String bilanPropose = recapService.proposeBilan(summary);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("historique", texte != null ? texte.getHistorique() : null);
        m.put("thematiques", texte != null && texte.getThematiques() != null ? texte.getThematiques() : defaultThemes);
        m.put("bilanGlobal", texte != null && texte.getBilanGlobal() != null ? texte.getBilanGlobal() : bilanPropose);
        m.put("bilanPropose", bilanPropose);
        return m;
    }

    private List<TableauDetaille> buildTableauxDetailles(
            int annee, boolean withCin, Set<String> impacteeIndexations, boolean doctorantsSoutenusComptes) {

        List<Chercheur> allChercheurs = chercheurRepository.findAll();
        List<Publication> pubsAnnee = publicationRepository.findAll().stream()
                .filter(Publication::estPubliee)
                .filter(p -> Objects.equals(RecapService.yearOf(p), annee))
                .toList();

        List<TableauDetaille> tables = new ArrayList<>();

        // 1. Corps A
        tables.add(buildChercheursTable(
                "corps_a",
                "Enseignants-chercheurs Corps A",
                "Nombre total des enseignants-chercheurs corps A",
                allChercheurs.stream()
                        .filter(c -> RecapService.isMembreActif(c, annee)
                                && c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR
                                && "A".equals(RecapService.corpsOf(c)))
                        .sorted(CHERCHEUR_ALPHA)
                        .toList(),
                withCin));

        // 2. Corps B
        tables.add(buildChercheursTable(
                "corps_b",
                "Enseignants-chercheurs Corps B",
                "Nombre total des enseignants-chercheurs corps B",
                allChercheurs.stream()
                        .filter(c -> RecapService.isMembreActif(c, annee)
                                && c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR
                                && "B".equals(RecapService.corpsOf(c)))
                        .sorted(CHERCHEUR_ALPHA)
                        .toList(),
                withCin));

        // 3. Doctorants
        List<Map<String, Object>> docRows = doctorantRepository.findAll().stream()
                .filter(d -> RecapService.isDoctorantCompte(d, annee, doctorantsSoutenusComptes))
                .sorted(ETUDIANT_ALPHA)
                .map(d -> etudiantRow(d, withCin))
                .toList();
        tables.add(table("doctorants", "Doctorants",
                List.of("Nom", "CIN", "Établissement", "Université"),
                docRows, "Nombre total des doctorants", true));

        // 4. Cadres équivalents assistant
        tables.add(buildChercheursTable(
                "cadres",
                "Cadres équivalents assistant",
                "Nombre total des cadres équivalents assistant",
                allChercheurs.stream()
                        .filter(c -> RecapService.isMembreActif(c, annee)
                                && c.getCategorie() == CategorieMembre.CADRE_ASSISTANT)
                        .sorted(CHERCHEUR_ALPHA)
                        .toList(),
                withCin));

        // 5. Étudiants en mastère de recherche
        List<Map<String, Object>> masterRows = masterienRepository.findAll().stream()
                .filter(m -> RecapService.isMasterienCompte(m, annee))
                .sorted(ETUDIANT_ALPHA)
                .map(m -> etudiantRow(m, withCin))
                .toList();
        tables.add(table("masteriens", "Étudiants en mastère de recherche",
                List.of("Nom", "CIN", "Établissement", "Université"),
                masterRows, "Nombre total des étudiants en mastère de recherche", true));

        // 6. Publications impactées (tri chronologique)
        Comparator<Publication> pubChrono = Comparator
                .comparing((Publication p) -> RecapService.yearOf(p), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(p -> nullToEmpty(p.getTitre()), String.CASE_INSENSITIVE_ORDER);

        List<Map<String, Object>> pubImpRows = pubsAnnee.stream()
                .filter(p -> RecapService.isPublicationImpactee(p, impacteeIndexations))
                .sorted(pubChrono)
                .map(p -> rowOf(
                        "Titre", p.getTitre(),
                        "Titre du journal", p.getVenue(),
                        "Année", RecapService.yearOf(p),
                        "Indexation", p.getIndexation() != null ? p.getIndexation().name() : null,
                        "Auteurs", formatAuteurs(p)))
                .toList();
        tables.add(table("publications_impactees", "Publications impactées",
                List.of("Titre", "Titre du journal", "Année", "Indexation", "Auteurs"),
                pubImpRows, "Nombre total des publications impactées", true));

        // 7. Ouvrages et Chapitres
        List<Map<String, Object>> ouvChapRows = pubsAnnee.stream()
                .filter(p -> p.getType() == TypePublication.OUVRAGE || p.getType() == TypePublication.CHAPITRE)
                .sorted(pubChrono)
                .map(p -> rowOf(
                        "Titre", p.getTitre(),
                        "Année", RecapService.yearOf(p),
                        "Éditeur", p.getEditeur(),
                        "Édition", p.getVenue(),
                        "Auteurs", formatAuteurs(p)))
                .toList();
        tables.add(table("ouvrages_chapitres", "Ouvrages et Chapitres",
                List.of("Titre", "Année", "Éditeur", "Édition", "Auteurs"),
                ouvChapRows, "Nombre total des ouvrages et chapitres", true));

        // 8. Brevets
        List<Map<String, Object>> brevetRows = brevetRepository.findByAnnee(annee).stream()
                .sorted(Comparator.comparing(Brevet::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(b -> nullToEmpty(b.getReference()), String.CASE_INSENSITIVE_ORDER))
                .map(b -> rowOf("Type", b.getType(), "Année", b.getAnnee(), "Référence", b.getReference()))
                .toList();
        tables.add(table("brevets", "Brevets",
                List.of("Type", "Année", "Référence"),
                brevetRows, "Nombre total des brevets", true));

        // 9. Obtentions végétales
        List<Map<String, Object>> obtRows = obtentionVegetaleRepository.findByAnnee(annee).stream()
                .sorted(Comparator.comparing(ObtentionVegetale::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(o -> nullToEmpty(o.getTitre()), String.CASE_INSENSITIVE_ORDER))
                .map(o -> rowOf("Titre", o.getTitre(), "Année", o.getAnnee(), "Référence", o.getReference()))
                .toList();
        tables.add(table("obtentions_vegetales", "Obtentions végétales",
                List.of("Titre", "Année", "Référence"),
                obtRows, "Nombre total des obtentions végétales", true));

        // 10. Habilitations
        List<Map<String, Object>> habRows = habilitationRepository.findByAnnee(annee).stream()
                .sorted(Comparator.comparing(Habilitation::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(h -> nullToEmpty(h.getTitre()), String.CASE_INSENSITIVE_ORDER))
                .map(h -> rowOf(
                        "Titre", h.getTitre(),
                        "Titulaire", h.getTitulaire() != null ? h.getTitulaire().getNom() + " " + h.getTitulaire().getPrenom() : h.getTitulaireNom(),
                        "Année", h.getAnnee(),
                        "Encadreur", h.getEncadreur() != null ? h.getEncadreur().getNom() + " " + h.getEncadreur().getPrenom() : h.getEncadreurNom()))
                .toList();
        tables.add(table("habilitations", "Habilitations",
                List.of("Titre", "Titulaire", "Année", "Encadreur"),
                habRows, "Nombre total des habilitations", true));

        // 11. Thèses soutenues
        List<Map<String, Object>> theseRows = theseRepository.findAll().stream()
                .filter(t -> Objects.equals(t.getAnneeSoutenance(), annee))
                .sorted(Comparator.comparing(These::getAnneeSoutenance, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(These::getDateSoutenance, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(t -> nullToEmpty(t.getTitre()), String.CASE_INSENSITIVE_ORDER))
                .map(t -> rowOf(
                        "Titre", t.getTitre(),
                        "Année", t.getAnneeSoutenance(),
                        "Année de première inscription", t.getAnneePremiereInscription(),
                        "Sujet", t.getSujet(),
                        "Encadrant", formatChercheurs(t.getEncadrants())))
                .toList();
        tables.add(table("theses_soutenues", "Thèses soutenues",
                List.of("Titre", "Année", "Année de première inscription", "Sujet", "Encadrant"),
                theseRows, "Nombre total des thèses soutenues", true));

        // 12. Mastères soutenus
        List<Map<String, Object>> masterSoutenuRows = masterSoutenuRepository.findAll().stream()
                .filter(m -> Objects.equals(m.getAnneeSoutenance(), annee))
                .sorted(Comparator.comparing(MasterSoutenu::getAnneeSoutenance, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(MasterSoutenu::getAnneePremiereInscription, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(m -> nullToEmpty(m.getSujet()), String.CASE_INSENSITIVE_ORDER))
                .map(m -> rowOf(
                        "Année", m.getAnneeSoutenance(),
                        "Année de première inscription", m.getAnneePremiereInscription(),
                        "Sujet", m.getSujet(),
                        "Encadrant", formatChercheurs(m.getEncadrants())))
                .toList();
        tables.add(table("masters_soutenus", "Mastères soutenus",
                List.of("Année", "Année de première inscription", "Sujet", "Encadrant"),
                masterSoutenuRows, "Nombre total des mastères soutenus", true));

        // 13. Séminaires / journées
        List<Map<String, Object>> semRows = evenementRepository.findAll().stream()
                .filter(e -> e.isOrganiseParLabo() && Objects.equals(RecapService.yearOf(e), annee))
                .sorted(Comparator.comparing((Evenement e) -> RecapService.yearOf(e), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Evenement::getDateDebut, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(e -> nullToEmpty(e.getTitre()), String.CASE_INSENSITIVE_ORDER))
                .map(e -> rowOf(
                        "Titre", e.getTitre(),
                        "Année", RecapService.yearOf(e),
                        "Organisateurs", e.getOrganisateurs(),
                        "Lieu", e.getLieu()))
                .toList();
        tables.add(table("seminaires", "Séminaires/journées",
                List.of("Titre", "Année", "Organisateurs", "Lieu"),
                semRows, "Nombre total des séminaires/journées", true));

        // 14. Conventions
        List<Map<String, Object>> convRows = conventionRepository.findByAnnee(annee).stream()
                .sorted(Comparator.comparing(Convention::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(c -> nullToEmpty(c.getReference()), String.CASE_INSENSITIVE_ORDER))
                .map(c -> rowOf(
                        "Année", c.getAnnee(),
                        "Référence", c.getReference(),
                        "Type", c.getType() != null ? c.getType().name() : null))
                .toList();
        tables.add(table("conventions", "Conventions",
                List.of("Année", "Référence", "Type"),
                convRows, "Nombre total des conventions", true));

        // 15. Projets
        List<Map<String, Object>> projRows = projetRepository.findAll().stream()
                .filter(p -> p.getAnnee() == null || Objects.equals(p.getAnnee(), annee))
                .sorted(Comparator.comparing(Projet::getAnnee, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(p -> nullToEmpty(p.getIntitule()), String.CASE_INSENSITIVE_ORDER))
                .map(p -> rowOf("Intitulé", p.getIntitule(), "Coordinateur", p.getCoordinateur()))
                .toList();
        tables.add(table("projets", "Projets",
                List.of("Intitulé", "Coordinateur"),
                projRows, "Nombre total des projets", true));

        // 16. Budget arrêté au 31 octobre (non surligné en jaune selon la spec)
        tables.add(buildBudgetTable(annee));

        return tables;
    }

    private TableauDetaille buildChercheursTable(String code, String titre, String totalPrefix, List<Chercheur> list, boolean withCin) {
        List<Map<String, Object>> rows = list.stream()
                .map(c -> rowOf(
                        "Grade", c.getGrade(),
                        "Nom et prénom", c.getNom() + " " + c.getPrenom(),
                        "N° CIN", withCin ? c.getCin() : null,
                        "Établissement", c.getEtablissement() != null ? c.getEtablissement().getNom() : null,
                        "Université", c.getEtablissement() != null ? c.getEtablissement().getUniversite() : null))
                .toList();
        return table(code, titre, List.of("Grade", "Nom et prénom", "N° CIN", "Établissement", "Université"), rows, totalPrefix, true);
    }

    private Map<String, Object> etudiantRow(Etudiant e, boolean withCin) {
        return rowOf(
                "Nom", e.getNom() + " " + e.getPrenom(),
                "CIN", withCin ? e.getCin() : null,
                "Établissement", e.getEtablissement() != null ? e.getEtablissement().getNom() : null,
                "Université", e.getEtablissement() != null ? e.getEtablissement().getUniversite() : null);
    }

    private TableauDetaille buildBudgetTable(int annee) {
        Map<RubriqueBudget, LigneBudget> byRubrique = new EnumMap<>(RubriqueBudget.class);
        for (LigneBudget lb : ligneBudgetRepository.findByCampagneAnnee(annee)) {
            if (lb.getRubrique() != null) byRubrique.put(lb.getRubrique(), lb);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        BigDecimal totalDispo = BigDecimal.ZERO;
        BigDecimal totalEng = BigDecimal.ZERO;
        for (RubriqueBudget r : RubriqueBudget.values()) {
            if (r == RubriqueBudget.TOTAL) continue;
            LigneBudget lb = byRubrique.get(r);
            BigDecimal dispo = lb != null && lb.getCreditsDisponibles() != null ? lb.getCreditsDisponibles() : BigDecimal.ZERO;
            BigDecimal eng = lb != null && lb.getCreditsEngages() != null ? lb.getCreditsEngages() : BigDecimal.ZERO;
            totalDispo = totalDispo.add(dispo);
            totalEng = totalEng.add(eng);
            rows.add(rowOf(
                    "Rubrique", labelBudget(r),
                    "Crédits disponibles", dispo,
                    "Crédits engagés", eng,
                    "Reliquat", dispo.subtract(eng)));
        }
        rows.add(rowOf(
                "Rubrique", "Total",
                "Crédits disponibles", totalDispo,
                "Crédits engagés", totalEng,
                "Reliquat", totalDispo.subtract(totalEng)));

        return TableauDetaille.builder()
                .code("budget")
                .titre("Budget arrêté au 31 octobre")
                .colonnes(List.of("Rubrique", "Crédits disponibles", "Crédits engagés", "Reliquat"))
                .lignes(rows)
                .total(rows.size() - 1)
                .totalPhrase("Nombre total des rubriques budgétaires : " + (rows.size() - 1))
                .surligneJaune(false)
                .build();
    }

    private static String labelBudget(RubriqueBudget r) {
        return switch (r) {
            case EQUIPEMENTS -> "Équipements";
            case SOUS_TRAITANCE -> "Sous-traitance";
            case CONSOMMABLES_PETITS_MATERIELS -> "Consommables et petits matériels";
            case MISSIONS -> "Missions";
            case STAGES -> "Stages";
            case DEPLACEMENT_HEBERGEMENT -> "Déplacement et hébergement";
            case MANIFESTATIONS_SCIENTIFIQUES -> "Manifestations scientifiques";
            case VACATIONS -> "Vacations";
            case DOCUMENTATION_RESEAUX -> "Documentation et réseaux";
            case MAINTENANCE_DIVERS -> "Maintenance et divers";
            case TOTAL -> "Total";
        };
    }

    private static TableauDetaille table(String code, String titre, List<String> colonnes,
                                         List<Map<String, Object>> lignes, String totalPrefix, boolean surligneJaune) {
        return TableauDetaille.builder()
                .code(code)
                .titre(titre)
                .colonnes(colonnes)
                .lignes(lignes)
                .total(lignes.size())
                .totalPhrase(totalPrefix + " : " + lignes.size())
                .surligneJaune(surligneJaune)
                .build();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static Map<String, Object> rowOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static String formatAuteurs(Publication p) {
        if (p.getAuteursTexte() != null && !p.getAuteursTexte().isBlank()) return p.getAuteursTexte();
        return formatChercheurs(p.getChercheurs());
    }

    private static String formatChercheurs(Set<Chercheur> set) {
        if (set == null || set.isEmpty()) return "";
        return set.stream()
                .map(c -> c.getNom() + " " + c.getPrenom())
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
