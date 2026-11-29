package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.*;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.util.TextUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * CRUD pour toutes les entités du module rapport d'activité (Binôme B).
 * Périmètre : StructureIdentite (F1), Campagne, TexteRapport (F2), LigneBudget,
 * Convention, Projet, Brevet, ObtentionVegetale, Habilitation, ReglesRapport.
 * Pas de calculs ici (prévu dans ReportCalculService — étape ultérieure).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReportDataService {

    private final StructureIdentiteRepository structureIdentiteRepository;
    private final CampagneRepository campagneRepository;
    private final TexteRapportRepository texteRapportRepository;
    private final LigneBudgetRepository ligneBudgetRepository;
    private final ConventionRepository conventionRepository;
    private final ProjetRepository projetRepository;
    private final BrevetRepository brevetRepository;
    private final ObtentionVegetaleRepository obtentionVegetaleRepository;
    private final HabilitationRepository habilitationRepository;
    private final ReglesRapportRepository reglesRapportRepository;
    private final ChercheurRepository chercheurRepository;
    private final AuditLogService auditLogService;

    // ═══════════════════════════ STRUCTURE IDENTITE ════════════════════════════

    public StructureIdentite getIdentite() {
        StructureIdentite identite = structureIdentiteRepository.findAll().stream().findFirst()
                .orElseGet(() -> {
                    // Singleton initialisé à la volée avec les valeurs DGRS
                    Chercheur directeur = chercheurRepository.findByDirecteurTrue().stream().findFirst().orElse(null);
                    StructureIdentite s = StructureIdentite.builder()
                            .universite("Université de Tunis El Manar")
                            .codeStructure("LR16ES06")
                            .denominationLR("Laboratoire d'Informatique LIMTIC")
                            .chef(directeur)
                            .grade(directeur != null ? directeur.getGrade() : null)
                            .email(directeur != null ? directeur.getEmail() : null)
                            .tel(directeur != null ? directeur.getTelephone() : null)
                            .build();
                    return structureIdentiteRepository.save(s);
                });
        if (identite.getChef() == null) {
            chercheurRepository.findByDirecteurTrue().stream().findFirst().ifPresent(identite::setChef);
        }
        return identite;
    }

    public StructureIdentite updateIdentite(StructureIdentiteDTO dto) {
        StructureIdentite s = getIdentite();
        if (dto.getUniversite() != null) s.setUniversite(dto.getUniversite());
        if (dto.getEtablissement() != null) s.setEtablissement(dto.getEtablissement());
        if (dto.getDenominationLR() != null) s.setDenominationLR(dto.getDenominationLR());
        if (dto.getCodeStructure() != null) s.setCodeStructure(dto.getCodeStructure());
        if (dto.getChefNomManuel() != null) s.setChefNomManuel(dto.getChefNomManuel());
        if (dto.getGrade() != null) s.setGrade(dto.getGrade());
        if (dto.getFonctionAdministrative() != null) s.setFonctionAdministrative(dto.getFonctionAdministrative());
        if (dto.getTel() != null) s.setTel(dto.getTel());
        if (dto.getFax() != null) s.setFax(dto.getFax());
        if (dto.getEmail() != null) s.setEmail(dto.getEmail());
        if (dto.getSiteWeb() != null) s.setSiteWeb(dto.getSiteWeb());
        audit("UPDATE", "StructureIdentite");
        return structureIdentiteRepository.save(s);
    }

    // ═══════════════════════════ CAMPAGNE ══════════════════════════════════════

    @Transactional(readOnly = true)
    public List<Campagne> getAllCampagnes() {
        return campagneRepository.findAllByOrderByAnneeDesc();
    }

    @Transactional(readOnly = true)
    public Campagne getCampagne(Long id) {
        return campagneRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Campagne introuvable : id=" + id));
    }

    @Transactional(readOnly = true)
    public Campagne getCampagneByAnnee(Integer annee) {
        return campagneRepository.findByAnnee(annee)
                .orElseThrow(() -> new EntityNotFoundException("Campagne introuvable pour l'année " + annee));
    }

    public Campagne createCampagne(CampagneDTO dto) {
        if (dto.getAnnee() == null) throw new ValidationException("L'année de la campagne est obligatoire.");
        if (campagneRepository.findByAnnee(dto.getAnnee()).isPresent()) {
            throw new ValidationException("Une campagne existe déjà pour l'année " + dto.getAnnee());
        }
        Campagne c = new Campagne();
        applyCampagne(c, dto);
        c.setCreePar(currentUser());
        audit("CREATE", "Campagne:" + dto.getAnnee());
        Campagne saved = campagneRepository.save(c);
        initReglesDefaut(saved);
        return saved;
    }

    public Campagne updateCampagne(Long id, CampagneDTO dto) {
        Campagne c = getCampagne(id);
        applyCampagne(c, dto);
        audit("UPDATE", "Campagne:" + c.getAnnee());
        return campagneRepository.save(c);
    }

    public void deleteCampagne(Long id) {
        Campagne c = getCampagne(id);
        if (c.getStatut() == StatutCampagne.CLOTUREE) {
            throw new ValidationException("Impossible de supprimer une campagne clôturée.");
        }
        campagneRepository.delete(c);
        audit("DELETE", "Campagne:" + c.getAnnee());
    }

    private void applyCampagne(Campagne c, CampagneDTO dto) {
        if (dto.getAnnee() != null) c.setAnnee(dto.getAnnee());
        if (dto.getStatut() != null) c.setStatut(dto.getStatut());
        if (dto.getDateDebut() != null) c.setDateDebut(LocalDate.parse(dto.getDateDebut()));
        if (dto.getDateEcheance() != null) c.setDateEcheance(LocalDate.parse(dto.getDateEcheance()));
        if (dto.getDateArreteBudget() != null) c.setDateArreteBudget(LocalDate.parse(dto.getDateArreteBudget()));
    }

    // ═══════════════════════════ TEXTE RAPPORT (F2) ════════════════════════════

    @Transactional(readOnly = true)
    public TexteRapport getTexteByCampagne(Long campagneId) {
        return texteRapportRepository.findByCampagneId(campagneId)
                .orElseGet(() -> {
                    TexteRapport t = new TexteRapport();
                    t.setCampagne(getCampagne(campagneId));
                    return t;
                });
    }

    public TexteRapport upsertTexte(TexteRapportDTO dto) {
        if (dto.getCampagneId() == null) throw new ValidationException("campagneId est obligatoire.");
        validateTexteLimits(dto);
        TexteRapport t = texteRapportRepository.findByCampagneId(dto.getCampagneId())
                .orElseGet(() -> {
                    TexteRapport nt = new TexteRapport();
                    nt.setCampagne(getCampagne(dto.getCampagneId()));
                    return nt;
                });
        if (dto.getHistorique() != null) t.setHistorique(dto.getHistorique());
        if (dto.getThematiques() != null) t.setThematiques(dto.getThematiques());
        if (dto.getBilanGlobal() != null) t.setBilanGlobal(dto.getBilanGlobal());
        audit("UPSERT", "TexteRapport:campagne=" + dto.getCampagneId());
        return texteRapportRepository.save(t);
    }

    private void validateTexteLimits(TexteRapportDTO dto) {
        if (dto.getHistorique() != null && dto.getHistorique().length() > 500) {
            throw new ValidationException("L'historique dépasse 500 caractères (" + dto.getHistorique().length() + ").");
        }
        if (dto.getBilanGlobal() != null && dto.getBilanGlobal().length() > 500) {
            throw new ValidationException("Le bilan global dépasse 500 caractères (" + dto.getBilanGlobal().length() + ").");
        }
    }

    // ═══════════════════════════ BUDGET ════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<LigneBudget> getBudget(Long campagneId) {
        return ligneBudgetRepository.findByCampagneIdOrderByRubrique(campagneId);
    }

    public LigneBudget upsertLigneBudget(LigneBudgetDTO dto) {
        if (dto.getCampagneId() == null || dto.getRubrique() == null) {
            throw new ValidationException("campagneId et rubrique sont obligatoires.");
        }
        LigneBudget lb = ligneBudgetRepository
                .findByCampagneIdAndRubrique(dto.getCampagneId(), dto.getRubrique())
                .orElseGet(() -> {
                    LigneBudget n = new LigneBudget();
                    n.setCampagne(getCampagne(dto.getCampagneId()));
                    n.setRubrique(dto.getRubrique());
                    return n;
                });
        if (dto.getCreditsDisponibles() != null) lb.setCreditsDisponibles(dto.getCreditsDisponibles());
        if (dto.getCreditsEngages() != null) lb.setCreditsEngages(dto.getCreditsEngages());
        audit("UPSERT", "LigneBudget:" + dto.getRubrique());
        return ligneBudgetRepository.save(lb);
    }

    public void deleteLigneBudget(Long id) {
        ligneBudgetRepository.delete(ligneBudgetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("LigneBudget introuvable : id=" + id)));
        audit("DELETE", "LigneBudget:" + id);
    }

    // ═══════════════════════════ CONVENTIONS ═══════════════════════════════════

    @Transactional(readOnly = true)
    public List<Convention> getAllConventions() {
        return conventionRepository.findAllByOrderByAnneeDescPartenaireAsc();
    }

    @Transactional(readOnly = true)
    public Convention getConvention(Long id) {
        return conventionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Convention introuvable : id=" + id));
    }

    public Convention createConvention(ConventionDTO dto) {
        if (dto.getPartenaire() == null || dto.getPartenaire().isBlank()) {
            throw new ValidationException("Le partenaire est obligatoire pour une convention.");
        }
        Convention c = new Convention();
        applyConvention(c, dto);
        audit("CREATE", "Convention");
        return conventionRepository.save(c);
    }

    public Convention updateConvention(Long id, ConventionDTO dto) {
        Convention c = getConvention(id);
        applyConvention(c, dto);
        audit("UPDATE", "Convention:" + id);
        return conventionRepository.save(c);
    }

    public void deleteConvention(Long id) {
        conventionRepository.delete(getConvention(id));
        audit("DELETE", "Convention:" + id);
    }

    private void applyConvention(Convention c, ConventionDTO dto) {
        if (dto.getAnnee() != null) c.setAnnee(dto.getAnnee());
        if (dto.getReference() != null) c.setReference(dto.getReference());
        if (dto.getType() != null) c.setType(dto.getType());
        if (dto.getPartenaire() != null) c.setPartenaire(dto.getPartenaire());
        if (dto.getObjet() != null) c.setObjet(dto.getObjet());
    }

    // ═══════════════════════════ PROJETS ═══════════════════════════════════════

    @Transactional(readOnly = true)
    public List<Projet> getAllProjets() {
        return projetRepository.findAllByOrderByAnneeDescIntituleAsc();
    }

    @Transactional(readOnly = true)
    public Projet getProjet(Long id) {
        return projetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Projet introuvable : id=" + id));
    }

    public Projet createProjet(ProjetDTO dto) {
        if (TextUtil.blankToNull(dto.getIntitule()) == null) {
            throw new ValidationException("L'intitulé du projet est obligatoire.");
        }
        Projet p = new Projet();
        applyProjet(p, dto);
        audit("CREATE", "Projet");
        return projetRepository.save(p);
    }

    public Projet updateProjet(Long id, ProjetDTO dto) {
        Projet p = getProjet(id);
        applyProjet(p, dto);
        audit("UPDATE", "Projet:" + id);
        return projetRepository.save(p);
    }

    public void deleteProjet(Long id) {
        projetRepository.delete(getProjet(id));
        audit("DELETE", "Projet:" + id);
    }

    private void applyProjet(Projet p, ProjetDTO dto) {
        if (dto.getIntitule() != null) p.setIntitule(dto.getIntitule());
        if (dto.getCoordinateur() != null) p.setCoordinateur(dto.getCoordinateur());
        if (dto.getAnnee() != null) p.setAnnee(dto.getAnnee());
        if (dto.getPartenaire() != null) p.setPartenaire(dto.getPartenaire());
    }

    // ═══════════════════════════ BREVETS ═══════════════════════════════════════

    @Transactional(readOnly = true)
    public List<Brevet> getAllBrevets() {
        return brevetRepository.findAllByOrderByAnneeDesc();
    }

    @Transactional(readOnly = true)
    public Brevet getBrevet(Long id) {
        return brevetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Brevet introuvable : id=" + id));
    }

    public Brevet createBrevet(BrevetDTO dto) {
        Brevet b = new Brevet();
        applyBrevet(b, dto);
        audit("CREATE", "Brevet");
        return brevetRepository.save(b);
    }

    public Brevet updateBrevet(Long id, BrevetDTO dto) {
        Brevet b = getBrevet(id);
        applyBrevet(b, dto);
        audit("UPDATE", "Brevet:" + id);
        return brevetRepository.save(b);
    }

    public void deleteBrevet(Long id) {
        brevetRepository.delete(getBrevet(id));
        audit("DELETE", "Brevet:" + id);
    }

    private void applyBrevet(Brevet b, BrevetDTO dto) {
        if (dto.getType() != null) b.setType(dto.getType());
        if (dto.getAnnee() != null) b.setAnnee(dto.getAnnee());
        if (dto.getReference() != null) b.setReference(dto.getReference());
        if (dto.getDescription() != null) b.setDescription(dto.getDescription());
    }

    // ═══════════════════════════ OBTENTIONS VÉGÉTALES ═══════════════════════════

    @Transactional(readOnly = true)
    public List<ObtentionVegetale> getAllObtentions() {
        return obtentionVegetaleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ObtentionVegetale getObtention(Long id) {
        return obtentionVegetaleRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ObtentionVegetale introuvable : id=" + id));
    }

    public ObtentionVegetale createObtention(ObtentionVegetaleDTO dto) {
        if (TextUtil.blankToNull(dto.getTitre()) == null) {
            throw new ValidationException("Le titre est obligatoire pour une obtention végétale.");
        }
        ObtentionVegetale o = new ObtentionVegetale();
        applyObtention(o, dto);
        audit("CREATE", "ObtentionVegetale");
        return obtentionVegetaleRepository.save(o);
    }

    public ObtentionVegetale updateObtention(Long id, ObtentionVegetaleDTO dto) {
        ObtentionVegetale o = getObtention(id);
        applyObtention(o, dto);
        audit("UPDATE", "ObtentionVegetale:" + id);
        return obtentionVegetaleRepository.save(o);
    }

    public void deleteObtention(Long id) {
        obtentionVegetaleRepository.delete(getObtention(id));
        audit("DELETE", "ObtentionVegetale:" + id);
    }

    private void applyObtention(ObtentionVegetale o, ObtentionVegetaleDTO dto) {
        if (dto.getTitre() != null) o.setTitre(dto.getTitre());
        if (dto.getAnnee() != null) o.setAnnee(dto.getAnnee());
        if (dto.getReference() != null) o.setReference(dto.getReference());
    }

    // ═══════════════════════════ HABILITATIONS ═════════════════════════════════

    @Transactional(readOnly = true)
    public List<Habilitation> getAllHabilitations() {
        return habilitationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Habilitation getHabilitation(Long id) {
        return habilitationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Habilitation introuvable : id=" + id));
    }

    public Habilitation createHabilitation(HabilitationDTO dto) {
        if (TextUtil.blankToNull(dto.getTitre()) == null) {
            throw new ValidationException("Le titre est obligatoire pour une habilitation.");
        }
        Habilitation h = new Habilitation();
        applyHabilitation(h, dto);
        audit("CREATE", "Habilitation");
        return habilitationRepository.save(h);
    }

    public Habilitation updateHabilitation(Long id, HabilitationDTO dto) {
        Habilitation h = getHabilitation(id);
        applyHabilitation(h, dto);
        audit("UPDATE", "Habilitation:" + id);
        return habilitationRepository.save(h);
    }

    public void deleteHabilitation(Long id) {
        habilitationRepository.delete(getHabilitation(id));
        audit("DELETE", "Habilitation:" + id);
    }

    private void applyHabilitation(Habilitation h, HabilitationDTO dto) {
        if (dto.getTitre() != null) h.setTitre(dto.getTitre());
        if (dto.getAnnee() != null) h.setAnnee(dto.getAnnee());
        if (dto.getUniversite() != null) h.setUniversite(dto.getUniversite());
        if (dto.getTitulaireNom() != null) h.setTitulaireNom(dto.getTitulaireNom());
        if (dto.getEncadreurNom() != null) h.setEncadreurNom(dto.getEncadreurNom());
        if (dto.getTitulaireId() != null) {
            h.setTitulaire(chercheurRepository.findById(dto.getTitulaireId())
                    .orElseThrow(() -> new EntityNotFoundException("Chercheur titulaire introuvable : id=" + dto.getTitulaireId())));
        }
        if (dto.getEncadreurId() != null) {
            h.setEncadreur(chercheurRepository.findById(dto.getEncadreurId())
                    .orElseThrow(() -> new EntityNotFoundException("Chercheur encadreur introuvable : id=" + dto.getEncadreurId())));
        }
    }

    // ═══════════════════════════ RÈGLES ════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<ReglesRapport> getAllRegles() {
        return reglesRapportRepository.findAll();
    }

    public ReglesRapport upsertRegle(String cle, String valeur) {
        ReglesRapport r = reglesRapportRepository.findById(cle)
                .orElseThrow(() -> new EntityNotFoundException("Règle inconnue : " + cle));
        r.setValeur(valeur);
        audit("UPDATE", "ReglesRapport:" + cle);
        return reglesRapportRepository.save(r);
    }

    // ═══════════════════════════ HELPERS ═══════════════════════════════════════

    private String currentUser() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }

    private void audit(String action, String entity) {
        auditLogService.logAction(action, entity, currentUser());
    }

    /**
     * Initialise les 4 règles paramétrables avec leurs valeurs par défaut
     * si elles n'existent pas encore (appelé à la création d'une campagne).
     */
    private void initReglesDefaut(Campagne campagne) {
        Map<String, String[]> defaults = Map.of(
            "publi_impactee_indexations",
                new String[]{"WOS", "Indexations comptant comme impactées (WOS, SCOPUS, AUTRES, AUCUNE séparées par virgule). Défaut : WOS"},
            "publi_articles_chapitres_inclut",
                new String[]{"CONFERENCE_NATIONALE,CHAPITRE,OUVRAGE", "Types Publication inclus dans la rubrique « articles et chapitres » (défaut DGRS 2025)"},
            "doctorants_soutenus_comptabilises",
                new String[]{"false", "Compter les doctorants ayant soutenu dans l'année dans le total doctorants (true/false)"},
            "projets_cooperation_internationale",
                new String[]{"false", "Compter les projets dans la rubrique coopération internationale (rapport 2025 affiche 0 malgré 5 projets)"}
        );
        for (Map.Entry<String, String[]> e : defaults.entrySet()) {
            if (!reglesRapportRepository.existsById(e.getKey())) {
                ReglesRapport r = ReglesRapport.builder()
                        .cle(e.getKey())
                        .valeur(e.getValue()[0])
                        .valeurDefaut(e.getValue()[0])
                        .description(e.getValue()[1])
                        .build();
                reglesRapportRepository.save(r);
            }
        }
    }
}
