package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ImportResult;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.security.CinCrypto;
import com.iatechnology.platform.util.CsvUtil;
import com.iatechnology.platform.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Import CSV des données du rapport d'activité 2025 (voir tools/import_rapport/extract_rapport_2025.py).
 *
 * Règles communes :
 *  - idempotent : réimporter le même fichier met à jour au lieu de dupliquer ;
 *  - une ligne invalide est signalée (erreurs) sans bloquer les autres ;
 *  - ce que l'on ne peut pas rattacher (auteur inconnu, établissement vide…) est signalé en avertissement ;
 *  - ordre conseillé : membres, publications, theses, masters, evenements (les 3 premiers rattachent
 *    des auteurs / encadrants aux fiches membres, qui doivent donc exister).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final EtablissementRepository etablissementRepository;
    private final PublicationRepository publicationRepository;
    private final TheseRepository theseRepository;
    private final MasterSoutenuRepository masterSoutenuRepository;
    private final EvenementRepository evenementRepository;
    private final ConventionRepository conventionRepository;
    private final ProjetRepository projetRepository;
    private final AuditLogService auditLogService;

    // ═══════════════════════════ MEMBRES ═══════════════════════════
    public ImportResult importMembres(InputStream in) throws IOException {
        ImportResult r = start("membres", in);
        List<Map<String, String>> rows = rows(r, in);
        Map<String, Etablissement> etabCache = new HashMap<>();
        Map<String, Chercheur> chercheurByName = new HashMap<>();
        for (Chercheur c : chercheurRepository.findAll()) index(chercheurByName, c);
        Map<String, Doctorant> doctorantByName = new HashMap<>();
        for (Doctorant d : doctorantRepository.findAll()) doctorantByName.putIfAbsent(nameKey(d.getNom(), d.getPrenom()), d);
        Map<String, Masterien> masterienByName = new HashMap<>();
        for (Masterien m : masterienRepository.findAll()) masterienByName.putIfAbsent(nameKey(m.getNom(), m.getPrenom()), m);

        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String nom = TextUtil.blankToNull(row.get("nom"));
                String prenom = TextUtil.blankToNull(row.get("prenom"));
                if (nom == null) { r.error("Ligne " + line + " : nom manquant"); continue; }
                if (prenom == null) {
                    prenom = "(à compléter)";
                    r.warn("Ligne " + line + " : prénom manquant pour " + nom);
                }
                String cin = CinCrypto.normalize(row.get("cin"));
                String categorie = TextUtil.blankToNull(row.get("categorie")) == null ? "" : row.get("categorie").trim().toUpperCase();
                Etablissement etab = findOrCreateEtablissement(row.get("etablissement"), row.get("universite"), etabCache);
                if (etab == null) r.warn("Ligne " + line + " : établissement manquant pour " + nom + " " + prenom);
                if (TextUtil.isYes(row.get("a_verifier"))) {
                    r.warn("Ligne " + line + " : séparation nom/prénom à vérifier : " + nom + " | " + prenom);
                }

                switch (categorie) {
                    case "ENSEIGNANT_CHERCHEUR":
                    case "CADRE_ASSISTANT": {
                        Chercheur c = null;
                        if (cin != null) c = chercheurRepository.findByCinHash(CinCrypto.hash(cin)).orElse(null);
                        if (c == null) {
                            Chercheur byName = chercheurByName.get(nameKey(nom, prenom));
                            if (byName != null && (cin == null || byName.getCin() == null)) c = byName;
                        }
                        boolean isNew = c == null;
                        if (isNew) c = new Chercheur();
                        c.setNom(nom);
                        c.setPrenom(prenom);
                        c.setCategorie(CategorieMembre.valueOf(categorie));
                        if (TextUtil.blankToNull(row.get("grade")) != null) c.setGrade(row.get("grade").trim());
                        if (etab != null) c.setEtablissement(etab);
                        if (cin != null) c.setCin(cin);
                        c = chercheurRepository.save(c);
                        index(chercheurByName, c);
                        count(r, isNew);
                        break;
                    }
                    case "DOCTORANT": {
                        Doctorant d = null;
                        if (cin != null) d = doctorantRepository.findByCinHash(CinCrypto.hash(cin)).orElse(null);
                        if (d == null) {
                            Doctorant byName = doctorantByName.get(nameKey(nom, prenom));
                            if (byName != null && (cin == null || byName.getCin() == null)) d = byName;
                        }
                        boolean isNew = d == null;
                        if (isNew) d = new Doctorant();
                        d.setNom(nom);
                        d.setPrenom(prenom);
                        if (etab != null) d.setEtablissement(etab);
                        if (cin != null) d.setCin(cin);
                        d = doctorantRepository.save(d);
                        doctorantByName.putIfAbsent(nameKey(nom, prenom), d);
                        count(r, isNew);
                        break;
                    }
                    case "MASTERIEN": {
                        Masterien m = null;
                        if (cin != null) m = masterienRepository.findByCinHash(CinCrypto.hash(cin)).orElse(null);
                        if (m == null) {
                            Masterien byName = masterienByName.get(nameKey(nom, prenom));
                            if (byName != null && (cin == null || byName.getCin() == null)) m = byName;
                        }
                        boolean isNew = m == null;
                        if (isNew) m = new Masterien();
                        m.setNom(nom);
                        m.setPrenom(prenom);
                        if (etab != null) m.setEtablissement(etab);
                        if (cin != null) m.setCin(cin);
                        m = masterienRepository.save(m);
                        masterienByName.putIfAbsent(nameKey(nom, prenom), m);
                        count(r, isNew);
                        break;
                    }
                    default:
                        r.error("Ligne " + line + " : catégorie inconnue « " + categorie + " » (" + nom + ")");
                }
            } catch (RuntimeException e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ PUBLICATIONS ═══════════════════════════
    public ImportResult importPublications(InputStream in) throws IOException {
        ImportResult r = start("publications", in);
        List<Map<String, String>> rows = rows(r, in);
        Map<String, Chercheur> byName = chercheurIndex();
        Map<String, Publication> existing = new HashMap<>();
        for (Publication p : publicationRepository.findAll()) {
            existing.put(TextUtil.fold(p.getTitre()) + "|" + yearOf(p), p);
        }

        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String titre = TextUtil.blankToNull(row.get("titre"));
                if (titre == null) { r.error("Ligne " + line + " : titre manquant"); continue; }
                Integer annee = TextUtil.parseYear(row.get("annee"));
                if (annee == null) r.warn("Ligne " + line + " : année manquante pour « " + shorten(titre) + " »");
                String key = TextUtil.fold(titre) + "|" + annee;

                Publication p = existing.get(key);
                boolean isNew = p == null;
                if (isNew) p = new Publication();
                p.setTitre(TextUtil.truncate(titre, 500));
                p.setAnnee(annee);
                if (annee != null && p.getDatePublication() == null) p.setDatePublication(LocalDate.of(annee, 1, 1));
                p.setVenue(TextUtil.truncate(TextUtil.blankToNull(row.get("venue")), 500));
                if (isNew) p.setType(guessType(row.get("type"), row.get("venue"))); // never override a manual correction
                p.setIndexation(parseIndexation(row.get("indexation")));
                p.setEstImpactee(TextUtil.isYes(row.get("est_impactee")));
                p.setEditeur(TextUtil.blankToNull(row.get("editeur")));
                p.setAuteursTexte(TextUtil.blankToNull(row.get("auteurs_texte")));
                Set<Chercheur> auteurs = resolve(row.get("auteurs_internes"), byName, r, "Ligne " + line);
                p.getChercheurs().addAll(auteurs);
                if (auteurs.isEmpty()) r.warn("Ligne " + line + " : aucun auteur interne rattaché pour « " + shorten(titre) + " »");
                p = publicationRepository.save(p);
                existing.put(key, p);
                count(r, isNew);
            } catch (RuntimeException e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ THÈSES ═══════════════════════════
    public ImportResult importTheses(InputStream in) throws IOException {
        ImportResult r = start("theses", in);
        List<Map<String, String>> rows = rows(r, in);
        Map<String, Chercheur> byName = chercheurIndex();
        Map<String, These> existing = new HashMap<>();
        for (These t : theseRepository.findAll()) existing.put(TextUtil.fold(t.getTitre()) + "|" + t.getAnneeSoutenance(), t);

        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String titre = TextUtil.blankToNull(row.get("titre"));
                if (titre == null) { r.error("Ligne " + line + " : titre manquant"); continue; }
                Integer annee = TextUtil.parseYear(row.get("annee_soutenance"));
                String key = TextUtil.fold(titre) + "|" + annee;
                These t = existing.get(key);
                boolean isNew = t == null;
                if (isNew) t = new These();
                t.setTitre(TextUtil.truncate(titre, 500));
                t.setAnneeSoutenance(annee);
                t.setAnneePremiereInscription(TextUtil.parseYear(row.get("annee_premiere_inscription")));
                t.setSujet(TextUtil.blankToNull(row.get("sujet")));
                t.getEncadrants().addAll(resolve(row.get("encadrants"), byName, r, "Ligne " + line));
                t = theseRepository.save(t);
                existing.put(key, t);
                count(r, isNew);
            } catch (RuntimeException e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ MASTÈRES SOUTENUS ═══════════════════════════
    public ImportResult importMasters(InputStream in) throws IOException {
        ImportResult r = start("masters", in);
        List<Map<String, String>> rows = rows(r, in);
        Map<String, Chercheur> byName = chercheurIndex();
        Map<String, MasterSoutenu> existing = new HashMap<>();
        for (MasterSoutenu m : masterSoutenuRepository.findAll()) existing.put(masterKey(m.getSujet(), m.getAnneeSoutenance()), m);

        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String sujet = TextUtil.blankToNull(row.get("sujet"));
                if (sujet == null) { r.error("Ligne " + line + " : sujet manquant"); continue; }
                Integer annee = TextUtil.parseYear(row.get("annee_soutenance"));
                String key = masterKey(sujet, annee);
                MasterSoutenu m = existing.get(key);
                boolean isNew = m == null;
                if (isNew) m = new MasterSoutenu();
                m.setSujet(sujet);
                m.setAnneeSoutenance(annee);
                m.setAnneePremiereInscription(TextUtil.parseYear(row.get("annee_premiere_inscription")));
                m.getEncadrants().addAll(resolve(row.get("encadrants"), byName, r, "Ligne " + line));
                m = masterSoutenuRepository.save(m);
                existing.put(key, m);
                count(r, isNew);
            } catch (RuntimeException e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ ÉVÉNEMENTS ═══════════════════════════
    public ImportResult importEvenements(InputStream in) throws IOException {
        ImportResult r = start("evenements", in);
        List<Map<String, String>> rows = rows(r, in);
        Map<String, Evenement> existing = new HashMap<>();
        for (Evenement e : evenementRepository.findAll()) existing.put(TextUtil.fold(e.getTitre()) + "|" + e.getAnnee(), e);

        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String titre = TextUtil.blankToNull(row.get("titre"));
                if (titre == null) { r.error("Ligne " + line + " : titre manquant"); continue; }
                Integer annee = TextUtil.parseYear(row.get("annee"));
                String key = TextUtil.fold(titre) + "|" + annee;
                Evenement e = existing.get(key);
                boolean isNew = e == null;
                if (isNew) {
                    e = new Evenement();
                    r.warn("Ligne " + line + " : « " + shorten(titre) + " » importé sans date exacte (année seulement) : à compléter");
                }
                e.setTitre(TextUtil.truncate(titre, 300));
                e.setAnnee(annee);
                e.setLieu(TextUtil.blankToNull(row.get("lieu")));
                e.setOrganisateurs(TextUtil.blankToNull(row.get("organisateurs")));
                e.setOrganiseParLabo(TextUtil.blankToNull(row.get("organise_par_labo")) == null || TextUtil.isYes(row.get("organise_par_labo")));
                e.setType(parseTypeEvenement(row.get("type")));
                e = evenementRepository.save(e);
                existing.put(key, e);
                count(r, isNew);
            } catch (RuntimeException ex) {
                r.error("Ligne " + line + " : " + ex.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ OUTILS ═══════════════════════════
    private ImportResult start(String type, InputStream in) {
        ImportResult r = new ImportResult();
        r.setType(type);
        return r;
    }

    private List<Map<String, String>> rows(ImportResult r, InputStream in) throws IOException {
        List<Map<String, String>> rows = CsvUtil.parse(in);
        r.setLignes(rows.size());
        return rows;
    }

    private ImportResult finish(ImportResult r) {
        String user = "System";
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getName() != null) user = a.getName();
        auditLogService.logAction("IMPORT", "ImportService:" + r.getType(), user);
        log.info("Import {} par {} : {} lignes, {} créés, {} mis à jour, {} ignorés",
                r.getType(), user, r.getLignes(), r.getCrees(), r.getMisAJour(), r.getIgnores());
        return r;
    }

    private void count(ImportResult r, boolean isNew) {
        if (isNew) r.setCrees(r.getCrees() + 1);
        else r.setMisAJour(r.getMisAJour() + 1);
    }

    private static String nameKey(String nom, String prenom) {
        return TextUtil.fold(nom + " " + prenom);
    }

    private static void index(Map<String, Chercheur> idx, Chercheur c) {
        idx.putIfAbsent(TextUtil.fold(c.getNom() + " " + c.getPrenom()), c);
        idx.putIfAbsent(TextUtil.fold(c.getPrenom() + " " + c.getNom()), c);
    }

    private Map<String, Chercheur> chercheurIndex() {
        Map<String, Chercheur> idx = new HashMap<>();
        for (Chercheur c : chercheurRepository.findAll()) index(idx, c);
        return idx;
    }

    /** "NOM Prénom;NOM Prénom" -> fiches membres. Les noms introuvables sont signalés. */
    private Set<Chercheur> resolve(String list, Map<String, Chercheur> idx, ImportResult r, String ctx) {
        Set<Chercheur> out = new HashSet<>();
        if (list == null || list.isBlank()) return out;
        for (String name : list.split(";")) {
            String n = name.trim();
            if (n.isEmpty()) continue;
            Chercheur c = idx.get(TextUtil.fold(n));
            if (c != null) out.add(c);
            else r.warn(ctx + " : membre introuvable (importez d'abord les membres) : " + n);
        }
        return out;
    }

    private Etablissement findOrCreateEtablissement(String nom, String universite, Map<String, Etablissement> cache) {
        String n = TextUtil.blankToNull(nom);
        if (n == null) return null;
        String key = TextUtil.fold(n);
        Etablissement e = cache.get(key);
        if (e == null) {
            e = etablissementRepository.findByNomIgnoreCase(n).orElse(null);
            if (e == null) {
                e = new Etablissement();
                e.setNom(TextUtil.truncate(n, 250));
                e.setUniversite(TextUtil.truncate(TextUtil.blankToNull(universite), 250));
                e = etablissementRepository.save(e);
            } else if (e.getUniversite() == null && TextUtil.blankToNull(universite) != null) {
                e.setUniversite(TextUtil.truncate(universite.trim(), 250));
            }
            cache.put(key, e);
        }
        return e;
    }

    private static int yearOf(Publication p) {
        if (p.getAnnee() != null) return p.getAnnee();
        return p.getDatePublication() == null ? 0 : p.getDatePublication().getYear();
    }

    private static String masterKey(String sujet, Integer annee) {
        String f = TextUtil.fold(sujet);
        return (f.length() > 150 ? f.substring(0, 150) : f) + "|" + annee;
    }

    private static String shorten(String s) {
        return s.length() > 60 ? s.substring(0, 60) + "…" : s;
    }

    /** Le rapport mélange revues et conférences dans une même liste : on déduit le type du nom de la venue. */
    static TypePublication guessType(String csvType, String venue) {
        String t = TextUtil.fold(csvType);
        if (t.equals("chapitre")) return TypePublication.CHAPITRE;
        if (t.equals("ouvrage")) return TypePublication.OUVRAGE;
        if (t.equals("article")) return TypePublication.ARTICLE;
        if (t.equals("conference")) return TypePublication.CONFERENCE;
        String v = TextUtil.fold(venue);
        String[] confWords = {"conference", "symposium", "workshop", "proceedings", "congress", "colloquium", "meeting"};
        for (String w : confWords) {
            if (v.contains(w)) return TypePublication.CONFERENCE;
        }
        return TypePublication.ARTICLE;
    }

    static IndexationPublication parseIndexation(String s) {
        String f = TextUtil.fold(s);
        if (f.isEmpty()) return null;
        if (f.equals("wos") || f.contains("jcr") || f.contains("web of science")) return IndexationPublication.WOS;
        if (f.contains("scopus")) return IndexationPublication.SCOPUS;
        if (f.equals("aucune")) return IndexationPublication.AUCUNE;
        return IndexationPublication.AUTRES;
    }

    private static TypeEvenement parseTypeEvenement(String s) {
        String f = TextUtil.fold(s);
        if (f.contains("conference")) return TypeEvenement.CONFERENCE;
        if (f.contains("seminaire")) return TypeEvenement.SEMINAIRE;
        if (f.contains("atelier")) return TypeEvenement.ATELIER;
        return TypeEvenement.JOURNEE_RECHERCHE;
    }

    // ═══════════════════════════ CONVENTIONS (Binôme B) ════════════════════════
    // Format CSV : annee;reference;type;partenaire;objet
    public ImportResult importConventions(InputStream in) throws IOException {
        ImportResult r = new ImportResult();
        r.setType("conventions");
        List<Map<String, String>> rows = CsvUtil.parse(in);
        r.setLignes(rows.size());
        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String reference = TextUtil.blankToNull(row.get("reference"));
                String partenaire = TextUtil.blankToNull(row.get("partenaire"));
                if (partenaire == null) partenaire = reference;
                if (partenaire == null) { r.error("Ligne " + line + " : partenaire et référence manquants"); continue; }
                Integer annee = TextUtil.parseYear(row.get("annee"));
                String truncPartenaire = TextUtil.truncate(partenaire, 300);
                boolean exists = conventionRepository.findByAnnee(annee).stream()
                        .anyMatch(existing -> truncPartenaire.equalsIgnoreCase(existing.getPartenaire()));
                if (exists) {
                    r.setIgnores(r.getIgnores() + 1);
                    continue;
                }
                Convention c = new Convention();
                c.setAnnee(annee);
                c.setReference(TextUtil.truncate(reference, 150));
                c.setPartenaire(truncPartenaire);
                c.setObjet(TextUtil.blankToNull(row.get("objet")));
                String typeStr = TextUtil.fold(row.get("type"));
                c.setType(typeStr.contains("inter") || typeStr.contains("coop")
                        ? TypeConvention.COOPERATION_INTERNATIONALE : TypeConvention.SOCIO_ECONOMIQUE);
                conventionRepository.save(c);
                r.setCrees(r.getCrees() + 1);
            } catch (Exception e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }

    // ═══════════════════════════ PROJETS (Binôme B) ════════════════════════════
    // Format CSV : intitule;coordinateur;annee;partenaire
    public ImportResult importProjets(InputStream in) throws IOException {
        ImportResult r = new ImportResult();
        r.setType("projets");
        List<Map<String, String>> rows = CsvUtil.parse(in);
        r.setLignes(rows.size());
        int line = 1;
        for (Map<String, String> row : rows) {
            line++;
            try {
                String intitule = TextUtil.blankToNull(row.get("intitule"));
                if (intitule == null) { r.error("Ligne " + line + " : intitule manquant"); continue; }
                boolean exists = projetRepository.findAll().stream()
                        .anyMatch(existing -> intitule.equalsIgnoreCase(existing.getIntitule()));
                if (exists) {
                    r.setIgnores(r.getIgnores() + 1);
                    continue;
                }
                Projet p = new Projet();
                p.setIntitule(intitule);
                p.setCoordinateur(TextUtil.truncate(TextUtil.blankToNull(row.get("coordinateur")), 200));
                p.setAnnee(TextUtil.parseYear(row.get("annee")));
                p.setPartenaire(TextUtil.truncate(TextUtil.blankToNull(row.get("partenaire")), 300));
                projetRepository.save(p);
                r.setCrees(r.getCrees() + 1);
            } catch (Exception e) {
                r.error("Ligne " + line + " : " + e.getMessage());
            }
        }
        return finish(r);
    }
}
