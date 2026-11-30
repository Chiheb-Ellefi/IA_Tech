package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportChecksDTO;
import com.iatechnology.platform.dto.ReportChecksDTO.CheckItem;
import com.iatechnology.platform.dto.ReportChecksDTO.Severite;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.security.CinCrypto;
import com.iatechnology.platform.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Contrôles avant génération du rapport (spec B §Contrôles avant génération).
 * Bloquants : empêchent la version finale.
 * Avertissements : signalés dans l'annexe de la version provisoire.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CheckService {

    private static final Pattern CIN_PATTERN = Pattern.compile("\\d{8}");

    private final StructureIdentiteRepository structureIdentiteRepository;
    private final TexteRapportRepository texteRapportRepository;
    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final PublicationRepository publicationRepository;
    private final TheseRepository theseRepository;
    private final MasterSoutenuRepository masterSoutenuRepository;
    private final ConventionRepository conventionRepository;
    private final LigneBudgetRepository ligneBudgetRepository;
    private final RecapService recapService;

    public ReportChecksDTO runChecks(int annee) {
        List<CheckItem> bloquants = new ArrayList<>();
        List<CheckItem> avertissements = new ArrayList<>();

        ReportSummaryDTO summary = recapService.computeSummary(annee);

        // ─── BLOQUANTS ──────────────────────────────────────────────────────────
        checkIdentiteF1(bloquants);
        TexteRapport texte = texteRapportRepository.findByCampagneAnnee(annee).orElse(null);
        checkTexteF2(texte, bloquants);
        checkCins(bloquants);
        checkPublicationsBloquants(annee, bloquants);
        checkChampsObligatoires(annee, bloquants);

        // ─── AVERTISSEMENTS ─────────────────────────────────────────────────────
        checkBilanContradictoire(texte, summary, avertissements);
        checkDoublonsPublications(annee, avertissements);
        checkBudget(annee, avertissements);
        checkThesesSansEncadrant(annee, avertissements);

        return ReportChecksDTO.builder()
                .annee(annee)
                .canGenerateFinal(bloquants.isEmpty())
                .bloquantCount(bloquants.size())
                .avertissementCount(avertissements.size())
                .bloquants(bloquants)
                .avertissements(avertissements)
                .build();
    }

    // 1. Identité F1 incomplète
    private void checkIdentiteF1(List<CheckItem> bloquants) {
        StructureIdentite id = structureIdentiteRepository.findAll().stream().findFirst().orElse(null);
        if (id == null) {
            bloquants.add(bloquant("F1_INCOMPLETE", "F1 Identité",
                    "L'identité du laboratoire (F1) n'est pas renseignée.", "StructureIdentite", null));
            return;
        }
        List<String> manquants = new ArrayList<>();
        if (isBlank(id.getUniversite())) manquants.add("université");
        if (isBlank(id.getEtablissement())) manquants.add("établissement");
        if (isBlank(id.getDenominationLR())) manquants.add("dénomination LR/UR");
        if (isBlank(id.getCodeStructure())) manquants.add("code structure");
        boolean hasChef = id.getChef() != null
                || !isBlank(id.getChefNomManuel())
                || !chercheurRepository.findByDirecteurTrue().isEmpty();
        if (!hasChef) manquants.add("chef LR/UR");
        if (isBlank(id.getEmail())) manquants.add("e-mail");

        if (!manquants.isEmpty()) {
            bloquants.add(bloquant("F1_INCOMPLETE", "F1 Identité",
                    "Identité F1 incomplète — champs manquants : " + String.join(", ", manquants),
                    "StructureIdentite", id.getId()));
        }
    }

    // 2. F2 > 500 caractères
    private void checkTexteF2(TexteRapport texte, List<CheckItem> bloquants) {
        if (texte == null) return;
        if (texte.getHistorique() != null && texte.getHistorique().length() > 500) {
            bloquants.add(bloquant("F2_HISTORIQUE_TROP_LONG", "F2 Résumé",
                    "L'historique dépasse 500 caractères (" + texte.getHistorique().length() + ").",
                    "TexteRapport", texte.getId()));
        }
        if (texte.getBilanGlobal() != null && texte.getBilanGlobal().length() > 500) {
            bloquants.add(bloquant("F2_BILAN_TROP_LONG", "F2 Résumé",
                    "Le bilan global dépasse 500 caractères (" + texte.getBilanGlobal().length() + ").",
                    "TexteRapport", texte.getId()));
        }
    }

    // 3. CIN invalide (≠ 8 chiffres) ou en double
    private void checkCins(List<CheckItem> bloquants) {
        Map<String, String> seenCins = new HashMap<>();

        for (Chercheur c : chercheurRepository.findAll()) {
            validateCin("Chercheur", c.getId(), c.getNom() + " " + c.getPrenom(), c.getCin(), seenCins, bloquants);
        }
        for (Doctorant d : doctorantRepository.findAll()) {
            validateCin("Doctorant", d.getId(), d.getNom() + " " + d.getPrenom(), d.getCin(), seenCins, bloquants);
        }
        for (Masterien m : masterienRepository.findAll()) {
            validateCin("Masterien", m.getId(), m.getNom() + " " + m.getPrenom(), m.getCin(), seenCins, bloquants);
        }
    }

    private void validateCin(String entite, Long id, String label, String rawCin,
                             Map<String, String> seenCins, List<CheckItem> bloquants) {
        String cin = CinCrypto.normalize(rawCin);
        if (cin == null) return;
        if (!CIN_PATTERN.matcher(cin).matches()) {
            bloquants.add(bloquant("CIN_INVALIDE", "Ressources humaines",
                    entite + " « " + label + " » : CIN invalide (8 chiffres attendus).",
                    entite, id));
            return;
        }
        String existing = seenCins.putIfAbsent(cin, entite + " « " + label + " »");
        if (existing != null) {
            bloquants.add(bloquant("CIN_DOUBLON", "Ressources humaines",
                    "CIN en double entre " + existing + " et " + entite + " « " + label + " ».",
                    entite, id));
        }
    }

    // 4. Publication sans auteur interne
    private void checkPublicationsBloquants(int annee, List<CheckItem> bloquants) {
        for (Publication p : publicationRepository.findAll().stream().filter(Publication::estPubliee).toList()) {
            if (!Objects.equals(RecapService.yearOf(p), annee)) continue;
            if (p.getChercheurs() == null || p.getChercheurs().isEmpty()) {
                bloquants.add(bloquant("PUB_SANS_AUTEUR_INTERNE", "Production scientifique",
                        "Publication sans auteur interne rattaché : « " + TextUtil.truncate(p.getTitre(), 80) + " ».",
                        "Publication", p.getId()));
            }
        }
    }

    // 5. Champ obligatoire manquant
    private void checkChampsObligatoires(int annee, List<CheckItem> bloquants) {
        for (Chercheur c : chercheurRepository.findAll()) {
            if (!RecapService.isMembreActif(c, annee)) continue;
            if (isBlank(c.getNom()) || isBlank(c.getPrenom())) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Ressources humaines",
                        "Chercheur #" + c.getId() + " : nom ou prénom manquant.", "Chercheur", c.getId()));
            }
            if (c.getCategorie() == CategorieMembre.ENSEIGNANT_CHERCHEUR && isBlank(c.getGrade())) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Ressources humaines",
                        "Enseignant-chercheur « " + c.getNom() + " " + c.getPrenom() + " » : grade manquant.",
                        "Chercheur", c.getId()));
            }
        }
        for (Publication p : publicationRepository.findAll().stream().filter(Publication::estPubliee).toList()) {
            if (!Objects.equals(RecapService.yearOf(p), annee)) continue;
            if (isBlank(p.getTitre()) || p.getType() == null) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Production scientifique",
                        "Publication #" + p.getId() + " : titre ou type manquant.", "Publication", p.getId()));
            }
        }
        for (These t : theseRepository.findAll()) {
            if (!Objects.equals(t.getAnneeSoutenance(), annee)) continue;
            if (isBlank(t.getTitre())) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Production scientifique",
                        "Thèse #" + t.getId() + " : titre manquant.", "These", t.getId()));
            }
        }
        for (MasterSoutenu m : masterSoutenuRepository.findAll()) {
            if (!Objects.equals(m.getAnneeSoutenance(), annee)) continue;
            if (isBlank(m.getSujet())) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Production scientifique",
                        "Mastère soutenu #" + m.getId() + " : sujet manquant.", "MasterSoutenu", m.getId()));
            }
        }
        for (Convention c : conventionRepository.findByAnnee(annee)) {
            if (isBlank(c.getPartenaire()) || c.getType() == null) {
                bloquants.add(bloquant("CHAMP_OBLIGATOIRE_MANQUANT", "Ouverture",
                        "Convention #" + c.getId() + " : partenaire ou type manquant.", "Convention", c.getId()));
            }
        }
    }

    // ─── AVERTISSEMENTS ─────────────────────────────────────────────────────────

    // A1. Bilan textuel contredisant le récapitulatif
    private void checkBilanContradictoire(TexteRapport texte, ReportSummaryDTO summary, List<CheckItem> avertissements) {
        if (texte == null || isBlank(texte.getBilanGlobal())) {
            avertissements.add(avertissement("BILAN_NON_RENSEIGNE", "F2 Résumé",
                    "Le bilan global (F2) n'est pas encore renseigné.", "TexteRapport", texte != null ? texte.getId() : null));
            return;
        }
        String bilan = TextUtil.fold(texte.getBilanGlobal());
        checkNombreDansBilan(bilan, "publications impactees", summary.getPublicationsImpactees(), texte.getId(), avertissements);
        checkNombreDansBilan(bilan, "theses", summary.getThesesSoutenues(), texte.getId(), avertissements);
        checkNombreDansBilan(bilan, "doctorants", summary.getDoctorants(), texte.getId(), avertissements);
        checkNombreDansBilan(bilan, "masteres", summary.getMastersSoutenus(), texte.getId(), avertissements);
        checkNombreDansBilan(bilan, "corps a", summary.getCorpsA(), texte.getId(), avertissements);
        checkNombreDansBilan(bilan, "corps b", summary.getCorpsB(), texte.getId(), avertissements);
    }

    private void checkNombreDansBilan(String bilanFold, String motCle, long valeurAttendue,
                                      Long texteId, List<CheckItem> avertissements) {
        Pattern p = Pattern.compile("(\\d+)\\s+" + Pattern.quote(motCle));
        Matcher m = p.matcher(bilanFold);
        if (m.find()) {
            long valTexte = Long.parseLong(m.group(1));
            if (valTexte != valeurAttendue) {
                avertissements.add(avertissement("BILAN_CONTRADICTOIRE", "F2 Résumé",
                        "Le bilan mentionne " + valTexte + " " + motCle + " alors que le récapitulatif calcule " + valeurAttendue + ".",
                        "TexteRapport", texteId));
            }
        }
    }

    // A2. Doublon probable de publication (DOI ou titre normalisé)
    private void checkDoublonsPublications(int annee, List<CheckItem> avertissements) {
        Map<String, Publication> byDoi = new HashMap<>();
        Map<String, Publication> byTitre = new HashMap<>();
        for (Publication p : publicationRepository.findAll().stream().filter(Publication::estPubliee).toList()) {
            if (!Objects.equals(RecapService.yearOf(p), annee)) continue;
            if (!isBlank(p.getDoi())) {
                String doiKey = p.getDoi().trim().toLowerCase(Locale.ROOT);
                Publication prev = byDoi.putIfAbsent(doiKey, p);
                if (prev != null) {
                    avertissements.add(avertissement("PUB_DOUBLON_PROBABLE", "Production scientifique",
                            "Doublon probable par DOI (" + p.getDoi() + ") entre publications #" + prev.getId() + " et #" + p.getId() + ".",
                            "Publication", p.getId()));
                }
            }
            String titleKey = TextUtil.fold(p.getTitre());
            if (!titleKey.isEmpty()) {
                Publication prev = byTitre.putIfAbsent(titleKey, p);
                if (prev != null) {
                    avertissements.add(avertissement("PUB_DOUBLON_PROBABLE", "Production scientifique",
                            "Doublon probable par titre normalisé (« " + TextUtil.truncate(p.getTitre(), 60) + " ») entre #" + prev.getId() + " et #" + p.getId() + ".",
                            "Publication", p.getId()));
                }
            }
        }
    }

    // A3 & A5. Budget non renseigné + Crédits engagés > disponibles
    private void checkBudget(int annee, List<CheckItem> avertissements) {
        List<LigneBudget> lignes = ligneBudgetRepository.findByCampagneAnnee(annee).stream()
                .filter(lb -> lb.getRubrique() != RubriqueBudget.TOTAL)
                .toList();
        if (lignes.isEmpty()) {
            avertissements.add(avertissement("BUDGET_NON_RENSEIGNE", "Budget",
                    "Le budget de l'année " + annee + " n'est pas renseigné.",
                    "LigneBudget", null));
            return;
        }
        for (LigneBudget lb : lignes) {
            if (lb.getCreditsEngages() != null && lb.getCreditsDisponibles() != null
                    && lb.getCreditsEngages().compareTo(lb.getCreditsDisponibles()) > 0) {
                avertissements.add(avertissement("BUDGET_DEPASSEMENT", "Budget",
                        "Rubrique " + lb.getRubrique() + " : crédits engagés (" + lb.getCreditsEngages()
                                + ") > crédits disponibles (" + lb.getCreditsDisponibles() + ").",
                        "LigneBudget", lb.getId()));
            }
        }
    }

    // A4. Thèse sans encadrant membre du labo
    private void checkThesesSansEncadrant(int annee, List<CheckItem> avertissements) {
        for (These t : theseRepository.findAll()) {
            if (!Objects.equals(t.getAnneeSoutenance(), annee)) continue;
            if (t.getEncadrants() == null || t.getEncadrants().isEmpty()) {
                avertissements.add(avertissement("THESE_SANS_ENCADRANT", "Production scientifique",
                        "Thèse sans encadrant membre du labo : « " + TextUtil.truncate(t.getTitre(), 70) + " ».",
                        "These", t.getId()));
            }
        }
    }

    // ─── HELPERS ────────────────────────────────────────────────────────────────

    private static CheckItem bloquant(String code, String rubrique, String message, String entite, Long id) {
        return CheckItem.builder()
                .code(code).severite(Severite.BLOQUANT).rubrique(rubrique)
                .message(message).entite(entite).entiteId(id)
                .build();
    }

    private static CheckItem avertissement(String code, String rubrique, String message, String entite, Long id) {
        return CheckItem.builder()
                .code(code).severite(Severite.AVERTISSEMENT).rubrique(rubrique)
                .message(message).entite(entite).entiteId(id)
                .build();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
