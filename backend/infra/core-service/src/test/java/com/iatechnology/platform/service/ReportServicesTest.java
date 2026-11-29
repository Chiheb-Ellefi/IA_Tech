package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportChecksDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.security.CinCrypto;
import org.apache.poi.xwpf.usermodel.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires JUnit 5 pour RecapService, CheckService et ReportPreviewService (Binôme B).
 */
class ReportServicesTest {

    private List<Chercheur> chercheurs;
    private List<Doctorant> doctorants;
    private List<Masterien> masteriens;
    private List<Publication> publications;
    private List<Brevet> brevets;
    private List<ObtentionVegetale> obtentions;
    private List<Habilitation> habilitations;
    private List<These> theses;
    private List<MasterSoutenu> mastersSoutenus;
    private List<Evenement> evenements;
    private List<Convention> conventions;
    private List<Projet> projets;
    private List<LigneBudget> lignesBudget;
    private List<ReglesRapport> regles;
    private List<StructureIdentite> identites;
    private List<TexteRapport> textes;
    private List<Domaine> domaines;

    private RecapService recapService;
    private CheckService checkService;
    private ReportPreviewService previewService;

    @BeforeAll
    static void initCrypto() {
        CinCrypto.init("test-only-cin-encryption-key-0123456789");
    }

    @BeforeEach
    void setUp() {
        chercheurs = new ArrayList<>();
        doctorants = new ArrayList<>();
        masteriens = new ArrayList<>();
        publications = new ArrayList<>();
        brevets = new ArrayList<>();
        obtentions = new ArrayList<>();
        habilitations = new ArrayList<>();
        theses = new ArrayList<>();
        mastersSoutenus = new ArrayList<>();
        evenements = new ArrayList<>();
        conventions = new ArrayList<>();
        projets = new ArrayList<>();
        lignesBudget = new ArrayList<>();
        regles = new ArrayList<>();
        identites = new ArrayList<>();
        textes = new ArrayList<>();
        domaines = new ArrayList<>();

        ChercheurRepository chercheurRepo = listRepo(ChercheurRepository.class, chercheurs);
        DoctorantRepository doctorantRepo = listRepo(DoctorantRepository.class, doctorants);
        MasterienRepository masterienRepo = listRepo(MasterienRepository.class, masteriens);
        PublicationRepository publicationRepo = listRepo(PublicationRepository.class, publications);
        BrevetRepository brevetRepo = listRepo(BrevetRepository.class, brevets);
        ObtentionVegetaleRepository obtentionRepo = listRepo(ObtentionVegetaleRepository.class, obtentions);
        HabilitationRepository habilitationRepo = listRepo(HabilitationRepository.class, habilitations);
        TheseRepository theseRepo = listRepo(TheseRepository.class, theses);
        MasterSoutenuRepository masterSoutenuRepo = listRepo(MasterSoutenuRepository.class, mastersSoutenus);
        EvenementRepository evenementRepo = listRepo(EvenementRepository.class, evenements);
        ConventionRepository conventionRepo = listRepo(ConventionRepository.class, conventions);
        ProjetRepository projetRepo = listRepo(ProjetRepository.class, projets);
        LigneBudgetRepository budgetRepo = listRepo(LigneBudgetRepository.class, lignesBudget);
        ReglesRapportRepository reglesRepo = listRepo(ReglesRapportRepository.class, regles);
        StructureIdentiteRepository identiteRepo = listRepo(StructureIdentiteRepository.class, identites);
        TexteRapportRepository texteRepo = listRepo(TexteRapportRepository.class, textes);
        DomaineRepository domaineRepo = listRepo(DomaineRepository.class, domaines);

        recapService = new RecapService(
                chercheurRepo, doctorantRepo, masterienRepo, publicationRepo,
                brevetRepo, obtentionRepo, habilitationRepo, theseRepo, masterSoutenuRepo,
                evenementRepo, conventionRepo, projetRepo, budgetRepo, reglesRepo
        );

        checkService = new CheckService(
                identiteRepo, texteRepo, chercheurRepo, doctorantRepo, masterienRepo,
                publicationRepo, theseRepo, masterSoutenuRepo, conventionRepo, budgetRepo, recapService
        );

        ReportDataService dataService = new ReportDataService(
                identiteRepo, listRepo(CampagneRepository.class, new ArrayList<>()),
                texteRepo, budgetRepo, conventionRepo, projetRepo, brevetRepo,
                obtentionRepo, habilitationRepo, reglesRepo, chercheurRepo,
                new AuditLogService(listRepo(AuditLogRepository.class, new ArrayList<>()))
        );

        previewService = new ReportPreviewService(
                dataService, recapService, null, domaineRepo, chercheurRepo, doctorantRepo,
                masterienRepo, publicationRepo, brevetRepo, obtentionRepo, habilitationRepo,
                theseRepo, masterSoutenuRepo, evenementRepo, conventionRepo, projetRepo,
                texteRepo, budgetRepo
        );
    }

    @Test
    void testCorpsABEtCadresCalcul() {
        chercheurs.add(chercheur(1L, "Prof", "Ali", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "12345678"));
        chercheurs.add(chercheur(2L, "MC", "Sami", "Maître de Conférences", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "22345678"));
        chercheurs.add(chercheur(3L, "MA", "Nadia", "Maître Assistant", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "32345678"));
        chercheurs.add(chercheur(4L, "Asst", "Amira", "Assistant", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "42345678"));
        chercheurs.add(chercheur(5L, "Ret", "Old", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.RETRAITE, LocalDate.of(2023, 9, 1), "52345678"));
        chercheurs.add(chercheur(6L, "Cadre", "Karim", "Ingénieur", CategorieMembre.CADRE_ASSISTANT, StatutMembre.ACTIF, null, "62345678"));

        ReportSummaryDTO summary = recapService.computeSummary(2025);

        assertEquals(2, summary.getCorpsA(), "Professeur + Maître de Conférences actifs en 2025");
        assertEquals(2, summary.getCorpsB(), "Maître Assistant + Assistant actifs en 2025");
        assertEquals(1, summary.getCadres(), "1 cadre équivalent assistant");
        assertEquals("I", summary.getRubriques().get(0).getNumero());
        assertEquals("II", summary.getRubriques().get(1).getNumero());
        assertEquals("III", summary.getRubriques().get(2).getNumero());
        assertEquals("IV", summary.getRubriques().get(3).getNumero());
    }

    @Test
    void testComptagePublicationsImpacteesSelonRegle() {
        Chercheur auteur = chercheur(1L, "Ben", "Ali", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "12345678");
        chercheurs.add(auteur);

        publications.add(pub(1L, "Paper WOS", 2025, TypePublication.ARTICLE, IndexationPublication.WOS, true, auteur));
        publications.add(pub(2L, "Paper Scopus", 2025, TypePublication.ARTICLE, IndexationPublication.SCOPUS, true, auteur));
        publications.add(pub(3L, "Chapitre 2025", 2025, TypePublication.CHAPITRE, IndexationPublication.AUCUNE, false, auteur));
        publications.add(pub(4L, "Paper 2024", 2024, TypePublication.ARTICLE, IndexationPublication.WOS, true, auteur));

        // Par défaut : seul WOS est compté comme impacté
        ReportSummaryDTO defaut = recapService.computeSummary(2025);
        assertEquals(1, defaut.getPublicationsImpactees());
        assertEquals(1, defaut.getArticlesEtChapitres());

        // Règle modifiée : WOS et SCOPUS comptent comme impactés
        regles.add(ReglesRapport.builder()
                .cle(RecapService.RULE_PUBLI_IMPACTEE_INDEXATIONS)
                .valeur("WOS,SCOPUS")
                .build());
        ReportSummaryDTO custom = recapService.computeSummary(2025);
        assertEquals(2, custom.getPublicationsImpactees());
    }

    @Test
    void testComptageThesesDeLAnnee() {
        These t1 = new These();
        t1.setId(1L);
        t1.setTitre("Thèse 2025 A");
        t1.setAnneeSoutenance(2025);

        These t2 = new These();
        t2.setId(2L);
        t2.setTitre("Thèse 2025 B");
        t2.setAnneeSoutenance(2025);

        These tOld = new These();
        tOld.setId(3L);
        tOld.setTitre("Thèse 2024");
        tOld.setAnneeSoutenance(2024);

        theses.addAll(List.of(t1, t2, tOld));

        ReportSummaryDTO summary = recapService.computeSummary(2025);
        assertEquals(2, summary.getThesesSoutenues());
    }

    @Test
    void testControlesBloquantsEtAvertissements() {
        // F1 complète mais CIN invalide + publication sans auteur interne
        Chercheur chef = chercheur(1L, "Chef", "Labo", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "123"); // CIN invalide != 8 chiffres
        chef.setDirecteur(true);
        chercheurs.add(chef);

        identites.add(StructureIdentite.builder()
                .id(1L)
                .universite("Université de Tunis El Manar")
                .etablissement("ISI")
                .denominationLR("LIMTIC")
                .codeStructure("LR16ES06")
                .chef(chef)
                .email("limtic@utm.tn")
                .build());

        Publication pubSansAuteur = pub(10L, "Article orphelin", 2025, TypePublication.ARTICLE, IndexationPublication.WOS, true, null);
        publications.add(pubSansAuteur);

        These theseSansEncadrant = new These();
        theseSansEncadrant.setId(20L);
        theseSansEncadrant.setTitre("Thèse sans encadrant");
        theseSansEncadrant.setAnneeSoutenance(2025);
        theses.add(theseSansEncadrant);

        Campagne camp = Campagne.builder().id(1L).annee(2025).build();
        lignesBudget.add(LigneBudget.builder()
                .id(1L)
                .campagne(camp)
                .rubrique(RubriqueBudget.EQUIPEMENTS)
                .creditsDisponibles(new BigDecimal("1000"))
                .creditsEngages(new BigDecimal("1500"))
                .build());

        ReportChecksDTO checks = checkService.runChecks(2025);

        assertFalse(checks.isCanGenerateFinal(), "Les bloquants doivent empêcher la version finale");
        assertTrue(checks.getBloquants().stream().anyMatch(c -> "CIN_INVALIDE".equals(c.getCode())));
        assertTrue(checks.getBloquants().stream().anyMatch(c -> "PUB_SANS_AUTEUR_INTERNE".equals(c.getCode())));
        assertTrue(checks.getAvertissements().stream().anyMatch(c -> "BUDGET_DEPASSEMENT".equals(c.getCode())));
        assertTrue(checks.getAvertissements().stream().anyMatch(c -> "THESE_SANS_ENCADRANT".equals(c.getCode())));
    }

    @Test
    void testPropositionBilanEtPreviewWithCin() {
        Chercheur c = chercheur(1L, "Ben", "Sami", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "87654321");
        c.setDirecteur(true);
        chercheurs.add(c);
        identites.add(StructureIdentite.builder()
                .id(1L).universite("UTM").etablissement("ISI").denominationLR("LIMTIC")
                .codeStructure("LR16ES06").chef(c).email("limtic@utm.tn").build());

        String bilan = recapService.proposeBilan(2025);
        assertNotNull(bilan);
        assertTrue(bilan.length() <= 500, "Le bilan proposé doit respecter la limite de 500 caractères");
        assertTrue(bilan.contains("2025"));

        ReportPreviewDTO withoutCin = previewService.buildPreview(2025, false);
        assertEquals("1", withoutCin.getSections().get(0).getNumero());
        assertEquals("4", withoutCin.getSections().get(3).getNumero());
        assertEquals("4.1", withoutCin.getSections().get(3).getTableaux().get(0).getNumero());
        assertNull(withoutCin.getSections().get(3).getTableaux().get(0).getLignes().get(0).get("N° CIN"));

        ReportPreviewDTO withCin = previewService.buildPreview(2025, true);
        assertEquals("87654321", withCin.getSections().get(3).getTableaux().get(0).getLignes().get(0).get("N° CIN"));
    }

    @Test
    void testGenerationDocxEtReouverturePoiAvecEtSansCin() throws Exception {
        Chercheur c = chercheur(1L, "Ben", "Sami", "Professeur", CategorieMembre.ENSEIGNANT_CHERCHEUR, StatutMembre.ACTIF, null, "99887766");
        c.setDirecteur(true);
        chercheurs.add(c);
        identites.add(StructureIdentite.builder()
                .id(1L).universite("UTM").etablissement("ISI").denominationLR("LIMTIC")
                .codeStructure("LR16ES06").chef(c).email("limtic@utm.tn").build());

        DocxReportGenerator docxGen = new DocxReportGenerator();
        ReportChecksDTO checks = checkService.runChecks(2025);

        // 1. Génération sans CIN (provisoire)
        ReportPreviewDTO previewNoCin = previewService.buildPreview(2025, false);
        byte[] docxBytesNoCin = docxGen.generate(previewNoCin, checks, true);
        assertTrue(docxBytesNoCin.length > 0);

        try (XWPFDocument reopened = new XWPFDocument(new ByteArrayInputStream(docxBytesNoCin))) {
            String fullText = extractAllText(reopened);
            assertTrue(fullText.contains("Nombre total des enseignants-chercheurs corps A : 1"), "La phrase de total doit être présente");
            assertTrue(fullText.contains("Nombre total des thèses soutenues : 0"));
            assertTrue(fullText.contains("VERSION PROVISOIRE"), "Bandeau provisoire attendu");
            assertTrue(fullText.contains("ANNEXE"), "Annexe des contrôles attendue");
            assertFalse(fullText.contains("99887766"), "Le CIN NE DOIT PAS apparaître quand withCin=false");
        }

        // 2. Génération avec CIN (finale)
        ReportPreviewDTO previewWithCin = previewService.buildPreview(2025, true);
        byte[] docxBytesWithCin = docxGen.generate(previewWithCin, checks, false);
        try (XWPFDocument reopened = new XWPFDocument(new ByteArrayInputStream(docxBytesWithCin))) {
            String fullText = extractAllText(reopened);
            assertTrue(fullText.contains("99887766"), "Le CIN DOIT apparaître quand withCin=true");
            assertFalse(fullText.contains("ANNEXE — Points à corriger"), "Pas d'annexe en version finale");
        }

        // 3. Vérification rapide PDF & XLSX/CSV
        PdfReportGenerator pdfGen = new PdfReportGenerator();
        byte[] pdfBytes = pdfGen.generate(previewNoCin, checks, true);
        assertTrue(pdfBytes.length > 100);

        SpreadsheetReportGenerator ssGen = new SpreadsheetReportGenerator();
        byte[] xlsxBytes = ssGen.generateXlsx(previewNoCin);
        assertTrue(xlsxBytes.length > 100);
    }

    private static String extractAllText(XWPFDocument doc) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph p : doc.getParagraphs()) {
            sb.append(p.getText()).append("\n");
        }
        for (XWPFTable t : doc.getTables()) {
            for (XWPFTableRow r : t.getRows()) {
                for (XWPFTableCell cell : r.getTableCells()) {
                    sb.append(cell.getText()).append(" | ");
                }
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    // ─── HELPERS ────────────────────────────────────────────────────────────────

    private static Chercheur chercheur(Long id, String nom, String prenom, String grade,
                                       CategorieMembre cat, StatutMembre statut,
                                       LocalDate dateSortie, String cin) {
        Chercheur c = new Chercheur();
        c.setId(id);
        c.setNom(nom);
        c.setPrenom(prenom);
        c.setGrade(grade);
        c.setCategorie(cat);
        c.setStatut(statut);
        c.setDateSortie(dateSortie);
        c.setCin(cin);
        return c;
    }

    private static Publication pub(Long id, String titre, int annee, TypePublication type,
                                   IndexationPublication idx, boolean impactee, Chercheur auteur) {
        Publication p = new Publication();
        p.setId(id);
        p.setTitre(titre);
        p.setAnnee(annee);
        p.setType(type);
        p.setIndexation(idx);
        p.setEstImpactee(impactee);
        if (auteur != null) p.setChercheurs(new HashSet<>(Set.of(auteur)));
        return p;
    }

    /** Crée un stub minimal d'un JpaRepository basé sur une liste en mémoire. */
    @SuppressWarnings("unchecked")
    private static <T, R> R listRepo(Class<R> repoClass, List<T> data) {
        return (R) Proxy.newProxyInstance(
                repoClass.getClassLoader(),
                new Class<?>[]{repoClass},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("findAll".equals(name) || "findAllByOrderByAnneeDesc".equals(name)) {
                        return new ArrayList<>(data);
                    }
                    if ("findByAnnee".equals(name) && args != null && args.length == 1) {
                        Integer year = (Integer) args[0];
                        return data.stream().filter(item -> matchesAnnee(item, year)).toList();
                    }
                    if ("findByAnneeAndType".equals(name) && args != null && args.length == 2) {
                        Integer year = (Integer) args[0];
                        Object type = args[1];
                        return data.stream().filter(item -> matchesAnnee(item, year) && matchesType(item, type)).toList();
                    }
                    if ("findByCampagneAnnee".equals(name) && args != null && args.length == 1) {
                        Integer year = (Integer) args[0];
                        return repoClass == TexteRapportRepository.class
                                ? data.stream().filter(item -> matchesCampagneAnnee(item, year)).findFirst()
                                : data.stream().filter(item -> matchesCampagneAnnee(item, year)).toList();
                    }
                    if ("findByDirecteurTrue".equals(name)) {
                        return data.stream().filter(item -> item instanceof Chercheur c && c.isDirecteur()).toList();
                    }
                    if ("save".equals(name) && args != null && args.length == 1) {
                        T entity = (T) args[0];
                        data.add(entity);
                        return entity;
                    }
                    if ("existsById".equals(name)) return false;
                    if ("findById".equals(name)) return Optional.empty();
                    return method.getReturnType() == List.class ? List.of() : Optional.empty();
                }
        );
    }

    private static boolean matchesAnnee(Object item, Integer year) {
        try {
            Object val = item.getClass().getMethod("getAnnee").invoke(item);
            return Objects.equals(val, year);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean matchesType(Object item, Object type) {
        try {
            Object val = item.getClass().getMethod("getType").invoke(item);
            return Objects.equals(val, type);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean matchesCampagneAnnee(Object item, Integer year) {
        try {
            Object camp = item.getClass().getMethod("getCampagne").invoke(item);
            if (camp == null) return false;
            Object val = camp.getClass().getMethod("getAnnee").invoke(camp);
            return Objects.equals(val, year);
        } catch (Exception e) {
            return false;
        }
    }
}
