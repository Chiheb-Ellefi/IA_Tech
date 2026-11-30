package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.dto.ReportSummaryDTO.LigneRecap;
import com.iatechnology.platform.dto.ReportSummaryDTO.RubriqueRecap;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Calcul du tableau récapitulatif annuel (spec B §3 et §Règles de calcul)
 * et proposition automatique du bilan global (F2).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecapService {

    public static final String RULE_PUBLI_IMPACTEE_INDEXATIONS = "publi_impactee_indexations";
    public static final String RULE_PUBLI_ARTICLES_CHAPITRES_INCLUT = "publi_articles_chapitres_inclut";
    public static final String RULE_DOCTORANTS_SOUTENUS = "doctorants_soutenus_comptabilises";
    public static final String RULE_PROJETS_COOP_INTL = "projets_cooperation_internationale";

    public static final String DEFAULT_PUBLI_IMPACTEE_INDEXATIONS = "WOS";
    public static final String DEFAULT_PUBLI_ARTICLES_CHAPITRES_INCLUT = "CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE";
    public static final String DEFAULT_DOCTORANTS_SOUTENUS = "false";
    public static final String DEFAULT_PROJETS_COOP_INTL = "false";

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
    private final LigneBudgetRepository ligneBudgetRepository;
    private final ReglesRapportRepository reglesRapportRepository;

    public ReportSummaryDTO computeSummary(int annee) {
        Map<String, String> regles = loadReglesMap();
        Set<String> impacteeIndexations = parseCsvSet(regles.get(RULE_PUBLI_IMPACTEE_INDEXATIONS));
        Set<String> articlesChapitresTypes = parseCsvSet(regles.get(RULE_PUBLI_ARTICLES_CHAPITRES_INCLUT));
        boolean doctorantsSoutenusComptes = Boolean.parseBoolean(regles.get(RULE_DOCTORANTS_SOUTENUS));
        boolean projetsCoopIntl = Boolean.parseBoolean(regles.get(RULE_PROJETS_COOP_INTL));

        // I. Ressources humaines
        List<Chercheur> chercheurs = chercheurRepository.findAll();
        long corpsA = chercheurs.stream()
                .filter(c -> isMembreActif(c, annee) && c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR && "A".equals(corpsOf(c)))
                .count();
        long corpsB = chercheurs.stream()
                .filter(c -> isMembreActif(c, annee) && c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR && "B".equals(corpsOf(c)))
                .count();
        long cadres = chercheurs.stream()
                .filter(c -> isMembreActif(c, annee) && c.getCategorie() == CategorieMembre.CADRE_ASSISTANT)
                .count();

        long doctorants = doctorantRepository.findAll().stream()
                .filter(d -> isDoctorantCompte(d, annee, doctorantsSoutenusComptes))
                .count();

        long masteriens = masterienRepository.findAll().stream()
                .filter(m -> isMasterienCompte(m, annee))
                .count();

        // II. Production scientifique
        List<Publication> pubsAnnee = publicationRepository.findAll().stream()
                .filter(Publication::estPubliee)
                .filter(p -> Objects.equals(yearOf(p), annee))
                .toList();

        long publicationsImpactees = pubsAnnee.stream()
                .filter(p -> isPublicationImpactee(p, impacteeIndexations))
                .count();
        long ouvrages = pubsAnnee.stream()
                .filter(p -> p.getType() == TypePublication.OUVRAGE)
                .count();
        long articlesEtChapitres = pubsAnnee.stream()
                .filter(p -> isArticleOuChapitre(p, impacteeIndexations, articlesChapitresTypes))
                .count();

        long brevets = brevetRepository.findByAnnee(annee).size();
        long obtentions = obtentionVegetaleRepository.findByAnnee(annee).size();
        long habilitations = habilitationRepository.findByAnnee(annee).size();
        long thesesSoutenues = theseRepository.findAll().stream()
                .filter(t -> Objects.equals(t.getAnneeSoutenance(), annee))
                .count();
        long mastersSoutenus = masterSoutenuRepository.findAll().stream()
                .filter(m -> Objects.equals(m.getAnneeSoutenance(), annee))
                .count();

        // III. Ouverture
        long seminaires = evenementRepository.findAll().stream()
                .filter(e -> e.isOrganiseParLabo() && Objects.equals(yearOf(e), annee))
                .count();
        long conventionsSocioEco = conventionRepository.findByAnneeAndType(annee, TypeConvention.SOCIO_ECONOMIQUE).size();
        long conventionsCoopIntl = conventionRepository.findByAnneeAndType(annee, TypeConvention.COOPERATION_INTERNATIONALE).size();
        long projetsCoop = projetsCoopIntl
                ? projetRepository.findAll().stream().filter(p -> p.getAnnee() == null || Objects.equals(p.getAnnee(), annee)).count()
                : 0L;
        long cooperationInternationale = conventionsCoopIntl + projetsCoop;

        // IV. Reliquat du budget
        BigDecimal reliquatBudget = ligneBudgetRepository.findByCampagneAnnee(annee).stream()
                .filter(lb -> lb.getRubrique() != RubriqueBudget.TOTAL)
                .map(LigneBudget::getReliquat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<RubriqueRecap> rubriques = buildRubriques(
                corpsA, corpsB, doctorants, masteriens, cadres,
                publicationsImpactees, ouvrages, articlesEtChapitres,
                brevets, obtentions, habilitations, thesesSoutenues, mastersSoutenus,
                seminaires, conventionsSocioEco, cooperationInternationale,
                reliquatBudget
        );

        return ReportSummaryDTO.builder()
                .annee(annee)
                .reglesAppliquees(regles)
                .rubriques(rubriques)
                .corpsA(corpsA)
                .corpsB(corpsB)
                .doctorants(doctorants)
                .masteriens(masteriens)
                .cadres(cadres)
                .publicationsImpactees(publicationsImpactees)
                .ouvrages(ouvrages)
                .articlesEtChapitres(articlesEtChapitres)
                .brevets(brevets)
                .obtentionsVegetales(obtentions)
                .habilitations(habilitations)
                .thesesSoutenues(thesesSoutenues)
                .mastersSoutenus(mastersSoutenus)
                .seminaires(seminaires)
                .conventionsSocioEco(conventionsSocioEco)
                .cooperationInternationale(cooperationInternationale)
                .reliquatBudget(reliquatBudget)
                .build();
    }

    /**
     * Propose automatiquement un bilan global (F2, ≤ 500 caractères) à partir du récapitulatif.
     */
    public String proposeBilan(int annee) {
        return proposeBilan(computeSummary(annee));
    }

    public String proposeBilan(ReportSummaryDTO s) {
        long totalRh = s.getCorpsA() + s.getCorpsB() + s.getDoctorants() + s.getMasteriens() + s.getCadres();
        String bilan = String.format(
                "En %d, le laboratoire compte %d membres (%d corps A, %d corps B, %d doctorants, %d mastériens, %d cadres). "
                        + "Production scientifique : %d publications impactées, %d ouvrages, %d articles/chapitres, %d thèses et %d mastères soutenus. "
                        + "Ouverture : %d séminaires, %d conventions socio-économiques et %d coopérations internationales.",
                s.getAnnee(), totalRh,
                s.getCorpsA(), s.getCorpsB(), s.getDoctorants(), s.getMasteriens(), s.getCadres(),
                s.getPublicationsImpactees(), s.getOuvrages(), s.getArticlesEtChapitres(),
                s.getThesesSoutenues(), s.getMastersSoutenus(),
                s.getSeminaires(), s.getConventionsSocioEco(), s.getCooperationInternationale()
        );
        return TextUtil.truncate(bilan, 500);
    }

    // ═══════════════════════════ RÈGLES & FILTRES PARTAGÉS ═════════════════════

    public Map<String, String> loadReglesMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(RULE_PUBLI_IMPACTEE_INDEXATIONS, DEFAULT_PUBLI_IMPACTEE_INDEXATIONS);
        map.put(RULE_PUBLI_ARTICLES_CHAPITRES_INCLUT, DEFAULT_PUBLI_ARTICLES_CHAPITRES_INCLUT);
        map.put(RULE_DOCTORANTS_SOUTENUS, DEFAULT_DOCTORANTS_SOUTENUS);
        map.put(RULE_PROJETS_COOP_INTL, DEFAULT_PROJETS_COOP_INTL);
        for (ReglesRapport r : reglesRapportRepository.findAll()) {
            if (r.getCle() != null && r.getValeur() != null) {
                map.put(r.getCle(), r.getValeur().trim());
            }
        }
        return map;
    }

    public static Set<String> parseCsvSet(String csv) {
        Set<String> set = new LinkedHashSet<>();
        if (csv == null || csv.isBlank()) return set;
        for (String part : csv.split(",")) {
            String t = part.trim().toUpperCase(Locale.ROOT);
            if (!t.isEmpty()) set.add(t);
        }
        return set;
    }

    /** Membre actif au moins un jour de l'année N. */
    public static boolean isMembreActif(Chercheur c, int annee) {
        if (c.getDateEntree() != null && c.getDateEntree().getYear() > annee) return false;
        if (c.getDateSortie() != null) {
            return c.getDateSortie().getYear() >= annee;
        }
        return c.getStatut() == StatutMembre.ACTIF;
    }

    public static String corpsOf(Chercheur c) {
        String corps = c.getCorps();
        if (corps != null) return corps;
        if (c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR && "assistant".equals(TextUtil.fold(c.getGrade()))) {
            return "B";
        }
        return null;
    }

    public static boolean isDoctorantCompte(Doctorant d, int annee, boolean inclureSoutenus) {
        if (d.getAnneePremiereInscription() != null && d.getAnneePremiereInscription() > annee) return false;
        if (d.getStatut() == StatutEtudiant.ABANDON) return false;
        if (d.getStatut() == StatutEtudiant.SOUTENU) {
            if (d.getDateSoutenance() != null && d.getDateSoutenance().getYear() > annee) return true;
            return inclureSoutenus && (d.getDateSoutenance() == null || d.getDateSoutenance().getYear() == annee);
        }
        return true;
    }

    public static boolean isMasterienCompte(Masterien m, int annee) {
        if (m.getAnneePremiereInscription() != null && m.getAnneePremiereInscription() > annee) return false;
        if (m.getStatut() == StatutEtudiant.ABANDON) return false;
        if (m.getStatut() == StatutEtudiant.DIPLOME || m.getStatut() == StatutEtudiant.SOUTENU) {
            return m.getDateSoutenance() != null && m.getDateSoutenance().getYear() > annee;
        }
        return true;
    }

    public static Integer yearOf(Publication p) {
        if (p.getAnnee() != null) return p.getAnnee();
        return p.getDatePublication() != null ? p.getDatePublication().getYear() : null;
    }

    public static Integer yearOf(Evenement e) {
        if (e.getAnnee() != null) return e.getAnnee();
        return e.getDateDebut() != null ? e.getDateDebut().getYear() : null;
    }

    public static boolean isPublicationImpactee(Publication p, Set<String> allowedIndexations) {
        if (!p.isEstImpactee()) return false;
        if (p.getIndexation() == null) return allowedIndexations.contains(IndexationPublication.AUCUNE.name());
        return allowedIndexations.contains(p.getIndexation().name());
    }

    public static boolean isArticleOuChapitre(Publication p, Set<String> impacteeIndexations, Set<String> includedTypes) {
        if (p.getType() == null) return false;
        if (isPublicationImpactee(p, impacteeIndexations)) return false;
        return includedTypes.contains(p.getType().name());
    }

    // ═══════════════════════════ CONSTRUCTION RUBRIQUES ════════════════════════

    private List<RubriqueRecap> buildRubriques(
            long corpsA, long corpsB, long doctorants, long masteriens, long cadres,
            long publicationsImpactees, long ouvrages, long articlesEtChapitres,
            long brevets, long obtentions, long habilitations, long thesesSoutenues, long mastersSoutenus,
            long seminaires, long conventionsSocioEco, long cooperationInternationale,
            BigDecimal reliquatBudget) {

        List<RubriqueRecap> list = new ArrayList<>();

        list.add(RubriqueRecap.builder()
                .titre("Ressources humaines")
                .lignes(List.of(
                        new LigneRecap("Enseignants-chercheurs corps A", String.valueOf(corpsA)),
                        new LigneRecap("Enseignants-chercheurs corps B", String.valueOf(corpsB)),
                        new LigneRecap("Doctorants", String.valueOf(doctorants)),
                        new LigneRecap("Étudiants (mastère de recherche)", String.valueOf(masteriens)),
                        new LigneRecap("Cadres équivalents assistant", String.valueOf(cadres))
                ))
                .build());

        list.add(RubriqueRecap.builder()
                .titre("Production scientifique")
                .lignes(List.of(
                        new LigneRecap("Publications impactées", String.valueOf(publicationsImpactees)),
                        new LigneRecap("Ouvrages", String.valueOf(ouvrages)),
                        new LigneRecap("Articles et chapitres d'ouvrage", String.valueOf(articlesEtChapitres)),
                        new LigneRecap("Brevets", String.valueOf(brevets)),
                        new LigneRecap("Obtentions végétales", String.valueOf(obtentions)),
                        new LigneRecap("Habilitations/agrégations HU", String.valueOf(habilitations)),
                        new LigneRecap("Thèses soutenues", String.valueOf(thesesSoutenues)),
                        new LigneRecap("Mastères soutenus", String.valueOf(mastersSoutenus))
                ))
                .build());

        list.add(RubriqueRecap.builder()
                .titre("Ouverture")
                .lignes(List.of(
                        new LigneRecap("Séminaires/journées/ateliers organisés", String.valueOf(seminaires)),
                        new LigneRecap("Conventions socio-économiques", String.valueOf(conventionsSocioEco)),
                        new LigneRecap("Conventions et projets de coopération internationale", String.valueOf(cooperationInternationale))
                ))
                .build());

        list.add(RubriqueRecap.builder()
                .titre("Reliquat du budget")
                .lignes(List.of(
                        new LigneRecap("Reliquat du budget", reliquatBudget.stripTrailingZeros().toPlainString())
                ))
                .build());

        // Numérotation romaine générée dynamiquement depuis l'ordre
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setNumero(toRoman(i + 1));
        }
        return list;
    }

    public static String toRoman(int number) {
        int[] values = {10, 9, 5, 4, 1};
        String[] numerals = {"X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        int n = number;
        for (int i = 0; i < values.length; i++) {
            while (n >= values[i]) {
                sb.append(numerals[i]);
                n -= values[i];
            }
        }
        return sb.toString();
    }
}
