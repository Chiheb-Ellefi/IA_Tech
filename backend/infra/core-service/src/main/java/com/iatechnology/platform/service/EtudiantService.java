package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.EtudiantDTO;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.exception.ConflictException;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.security.CinCrypto;
import com.iatechnology.platform.util.TextUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Gestion des doctorants (F4) et des étudiants en mastère (F6). */
@Service
@RequiredArgsConstructor
@Transactional
public class EtudiantService {

    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final ChercheurRepository chercheurRepository;
    private final EtablissementRepository etablissementRepository;
    private final DomaineRepository domaineRepository;

    // ═══════════════ DOCTORANTS ═══════════════
    @Transactional(readOnly = true)
    public List<Doctorant> getAllDoctorants() {
        List<Doctorant> all = doctorantRepository.findAll();
        all.sort((a, b) -> a.getNom().compareToIgnoreCase(b.getNom()));
        return all;
    }

    @Transactional(readOnly = true)
    public Doctorant getDoctorantById(Long id) {
        return doctorantRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Doctorant not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public EtudiantDTO getDoctorantAdmin(Long id) {
        Doctorant d = getDoctorantById(id);
        EtudiantDTO dto = baseDto(d);
        dto.setSujet(d.getSujetThese());
        dto.setEncadrantIds(ids(d.getDirecteurs()));
        return dto;
    }

    public Doctorant createDoctorant(EtudiantDTO dto) {
        Doctorant d = new Doctorant();
        applyDoctorant(d, dto);
        return doctorantRepository.save(d);
    }

    public Doctorant updateDoctorant(Long id, EtudiantDTO dto) {
        Doctorant d = getDoctorantById(id);
        applyDoctorant(d, dto);
        return doctorantRepository.save(d);
    }

    public void deleteDoctorant(Long id) {
        doctorantRepository.delete(getDoctorantById(id));
    }

    private void applyDoctorant(Doctorant d, EtudiantDTO dto) {
        applyCommon(d, dto, h -> doctorantRepository.findByCinHash(h));
        d.setSujetThese(dto.getSujet());
        d.setDirecteurs(resolveChercheurs(dto.getEncadrantIds()));
        if (d.getStatut() == StatutEtudiant.DIPLOME) {
            throw new ValidationException("Un doctorant est « soutenu », pas « diplômé ».");
        }
    }

    // ═══════════════ MASTÉRIENS ═══════════════
    @Transactional(readOnly = true)
    public List<Masterien> getAllMasteriens() {
        List<Masterien> all = masterienRepository.findAll();
        all.sort((a, b) -> a.getNom().compareToIgnoreCase(b.getNom()));
        return all;
    }

    @Transactional(readOnly = true)
    public Masterien getMasterienById(Long id) {
        return masterienRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Masterien not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public EtudiantDTO getMasterienAdmin(Long id) {
        Masterien m = getMasterienById(id);
        EtudiantDTO dto = baseDto(m);
        dto.setSujet(m.getSujetMemoire());
        dto.setPromotion(m.getPromotion());
        dto.setEncadrantIds(ids(m.getEncadrants()));
        return dto;
    }

    public Masterien createMasterien(EtudiantDTO dto) {
        Masterien m = new Masterien();
        applyMasterien(m, dto);
        return masterienRepository.save(m);
    }

    public Masterien updateMasterien(Long id, EtudiantDTO dto) {
        Masterien m = getMasterienById(id);
        applyMasterien(m, dto);
        return masterienRepository.save(m);
    }

    public void deleteMasterien(Long id) {
        masterienRepository.delete(getMasterienById(id));
    }

    private void applyMasterien(Masterien m, EtudiantDTO dto) {
        applyCommon(m, dto, h -> masterienRepository.findByCinHash(h));
        m.setSujetMemoire(dto.getSujet());
        m.setPromotion(TextUtil.blankToNull(dto.getPromotion()));
        m.setEncadrants(resolveChercheurs(dto.getEncadrantIds()));
        if (m.getStatut() == StatutEtudiant.SOUTENU) {
            throw new ValidationException("Un étudiant en mastère est « diplômé », pas « soutenu ».");
        }
    }

    // ═══════════════ COMMUN ═══════════════
    private void applyCommon(Etudiant e, EtudiantDTO dto, Function<String, Optional<? extends Etudiant>> findByCinHash) {
        String nom = TextUtil.blankToNull(dto.getNom());
        String prenom = TextUtil.blankToNull(dto.getPrenom());
        if (nom == null || prenom == null) {
            throw new ValidationException("Le nom et le prénom sont obligatoires.");
        }
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setEmail(TextUtil.blankToNull(dto.getEmail()));
        e.setPhoto(dto.getPhoto());
        e.setMention(TextUtil.blankToNull(dto.getMention()));
        e.setDateSoutenance(dto.getDateSoutenance());

        Integer annee = dto.getAnneePremiereInscription();
        if (annee != null && annee > LocalDate.now().getYear()) {
            throw new ValidationException("L'année de première inscription ne peut pas être dans le futur.");
        }
        e.setAnneePremiereInscription(annee);

        StatutEtudiant statut = TextUtil.blankToNull(dto.getStatut()) == null
                ? StatutEtudiant.EN_COURS : StatutEtudiant.valueOf(dto.getStatut());
        e.setStatut(statut);
        if ((statut == StatutEtudiant.SOUTENU || statut == StatutEtudiant.DIPLOME) && dto.getDateSoutenance() == null) {
            throw new ValidationException("La date de soutenance est obligatoire pour un statut « soutenu / diplômé ».");
        }

        e.setEtablissement(dto.getEtablissementId() == null ? null
                : etablissementRepository.findById(dto.getEtablissementId())
                    .orElseThrow(() -> new EntityNotFoundException("Etablissement not found with id: " + dto.getEtablissementId())));
        e.setAxe(dto.getAxeId() == null ? null
                : domaineRepository.findById(dto.getAxeId())
                    .orElseThrow(() -> new EntityNotFoundException("Domaine not found with id: " + dto.getAxeId())));

        // CIN : null = inchangé, "" = effacer ; unicité sur l'empreinte
        if (dto.getCin() != null) {
            String cin = CinCrypto.normalize(dto.getCin());
            if (cin != null) {
                Optional<? extends Etudiant> other = findByCinHash.apply(CinCrypto.hash(cin));
                if (other.isPresent() && (e.getId() == null || !other.get().getId().equals(e.getId()))) {
                    throw new ConflictException("Ce numéro de CIN est déjà enregistré.");
                }
            }
            e.setCin(cin);
        }
    }

    private EtudiantDTO baseDto(Etudiant e) {
        EtudiantDTO dto = new EtudiantDTO();
        dto.setId(e.getId());
        dto.setNom(e.getNom());
        dto.setPrenom(e.getPrenom());
        dto.setEmail(e.getEmail());
        dto.setPhoto(e.getPhoto());
        dto.setCin(e.getCin());
        dto.setEtablissementId(e.getEtablissement() == null ? null : e.getEtablissement().getId());
        dto.setAnneePremiereInscription(e.getAnneePremiereInscription());
        dto.setDateSoutenance(e.getDateSoutenance());
        dto.setMention(e.getMention());
        dto.setStatut(e.getStatut() == null ? null : e.getStatut().name());
        dto.setAxeId(e.getAxe() == null ? null : e.getAxe().getId());
        return dto;
    }

    private Set<Long> ids(Set<Chercheur> chercheurs) {
        return chercheurs.stream().map(Chercheur::getId).collect(Collectors.toSet());
    }

    private Set<Chercheur> resolveChercheurs(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) return new HashSet<>();
        return new HashSet<>(chercheurRepository.findAllById(ids));
    }
}
