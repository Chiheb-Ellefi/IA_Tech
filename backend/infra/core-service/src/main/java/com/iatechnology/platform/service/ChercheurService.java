package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ChercheurDTO;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.Domaine;
import com.iatechnology.platform.repository.ChercheurRepository;
import com.iatechnology.platform.repository.DomaineRepository;
import jakarta.persistence.EntityNotFoundException;
import com.iatechnology.platform.entity.CategorieMembre;
import com.iatechnology.platform.entity.Etablissement;
import com.iatechnology.platform.entity.StatutMembre;
import com.iatechnology.platform.exception.ConflictException;
import com.iatechnology.platform.repository.EtablissementRepository;
import com.iatechnology.platform.security.CinCrypto;
import com.iatechnology.platform.util.TextUtil;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class ChercheurService {

    private final ChercheurRepository chercheurRepository;
    private final DomaineRepository domaineRepository;
    private final EtablissementRepository etablissementRepository;

    // ─── READ ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Chercheur> getAllChercheurs() {
        return chercheurRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Chercheur getChercheurById(Long id) {
        return chercheurRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Chercheur not found with id: " + id));
    }

    // ─── CREATE ─────────────────────────────────────────────────────────────

    public Chercheur createChercheur(ChercheurDTO dto) {
        Chercheur chercheur = mapDtoToEntity(dto, new Chercheur());
        return chercheurRepository.save(chercheur);
    }

    // ─── UPDATE ─────────────────────────────────────────────────────────────

    public Chercheur updateChercheur(Long id, ChercheurDTO dto) {
        Chercheur existing = getChercheurById(id);
        mapDtoToEntity(dto, existing);
        return chercheurRepository.save(existing);
    }

    // ─── DELETE ─────────────────────────────────────────────────────────────

    public void deleteChercheur(Long id) {
        Chercheur chercheur = getChercheurById(id);
        // Détacher des publications pour éviter les contraintes FK
        chercheur.getPublications().forEach(p -> p.getChercheurs().remove(chercheur));
        domaineRepository.findAll().forEach(d -> d.getResponsables().remove(chercheur));
        chercheurRepository.delete(chercheur);
    }

    // ─── ADMIN READ (inclut le CIN) & DIRECTEUR ─────────────────────────────
    @Transactional(readOnly = true)
    public ChercheurDTO getChercheurAdmin(Long id) {
        return toDto(getChercheurById(id));
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Chercheur> getDirecteur() {
        List<Chercheur> directeurs = chercheurRepository.findByDirecteurTrue();
        return directeurs.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(directeurs.get(0));
    }

    private ChercheurDTO toDto(Chercheur c) {
        return ChercheurDTO.builder()
                .id(c.getId())
                .nom(c.getNom())
                .prenom(c.getPrenom())
                .email(c.getEmail())
                .telephone(c.getTelephone())
                .specialite(c.getSpecialite())
                .photo(c.getPhoto())
                .dateNaissance(c.getDateNaissance())
                .biographie(c.getBiographie())
                .domaineIds(c.getDomaines().stream().map(Domaine::getId).collect(Collectors.toSet()))
                .grade(c.getGrade())
                .categorie(c.getCategorie() == null ? null : c.getCategorie().name())
                .statut(c.getStatut() == null ? null : c.getStatut().name())
                .bureau(c.getBureau())
                .orcid(c.getOrcid())
                .googleScholarUrl(c.getGoogleScholarUrl())
                .researchGateUrl(c.getResearchGateUrl())
                .linkedinUrl(c.getLinkedinUrl())
                .dateEntree(c.getDateEntree())
                .dateSortie(c.getDateSortie())
                .directeur(c.isDirecteur())
                .motDirecteur(c.getMotDirecteur())
                .etablissementId(c.getEtablissement() == null ? null : c.getEtablissement().getId())
                .cin(c.getCin())
                .corps(c.getCorps())
                .build();
    }

    // ─── SEARCH ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Chercheur> searchByNom(String nom) {
        return chercheurRepository.findByNomContainingIgnoreCase(nom);
    }

    @Transactional(readOnly = true)
    public List<Chercheur> searchByDomaine(Long domaineId) {
        return chercheurRepository.findByDomainesId(domaineId);
    }

    @Transactional(readOnly = true)
    public List<Chercheur> searchBySpecialite(String specialite) {
        return chercheurRepository.findBySpecialiteContainingIgnoreCase(specialite);
    }

    // ─── MAPPER ─────────────────────────────────────────────────────────────

    private Chercheur mapDtoToEntity(ChercheurDTO dto, Chercheur chercheur) {
        chercheur.setNom(dto.getNom());
        chercheur.setPrenom(dto.getPrenom());
        chercheur.setEmail(TextUtil.blankToNull(dto.getEmail())); // "" must not reach the unique column
        chercheur.setTelephone(dto.getTelephone());
        chercheur.setSpecialite(dto.getSpecialite());
        chercheur.setPhoto(dto.getPhoto());
        chercheur.setDateNaissance(dto.getDateNaissance());
        chercheur.setBiographie(dto.getBiographie());

        // ─── Champs du cahier des charges (F3 / F5 / §3.2 / §3.3) ───
        chercheur.setGrade(TextUtil.blankToNull(dto.getGrade()));
        if (TextUtil.blankToNull(dto.getCategorie()) != null) {
            chercheur.setCategorie(CategorieMembre.valueOf(dto.getCategorie()));
        }
        if (TextUtil.blankToNull(dto.getStatut()) != null) {
            chercheur.setStatut(StatutMembre.valueOf(dto.getStatut()));
        }
        chercheur.setBureau(TextUtil.blankToNull(dto.getBureau()));
        chercheur.setOrcid(TextUtil.blankToNull(dto.getOrcid()));
        chercheur.setGoogleScholarUrl(TextUtil.blankToNull(dto.getGoogleScholarUrl()));
        chercheur.setResearchGateUrl(TextUtil.blankToNull(dto.getResearchGateUrl()));
        chercheur.setLinkedinUrl(TextUtil.blankToNull(dto.getLinkedinUrl()));
        chercheur.setDateEntree(dto.getDateEntree());
        chercheur.setDateSortie(dto.getDateSortie());
        chercheur.setMotDirecteur(dto.getMotDirecteur());

        if (dto.getEtablissementId() != null) {
            Etablissement etab = etablissementRepository.findById(dto.getEtablissementId())
                    .orElseThrow(() -> new EntityNotFoundException("Etablissement not found with id: " + dto.getEtablissementId()));
            chercheur.setEtablissement(etab);
        } else {
            chercheur.setEtablissement(null);
        }

        // CIN : null = inchangé, "" = effacer. Unicité contrôlée sur l'empreinte (le CIN n'est jamais cherché en clair).
        if (dto.getCin() != null) {
            String cin = CinCrypto.normalize(dto.getCin());
            if (cin != null) {
                chercheurRepository.findByCinHash(CinCrypto.hash(cin)).ifPresent(other -> {
                    if (chercheur.getId() == null || !other.getId().equals(chercheur.getId())) {
                        throw new ConflictException("Ce numéro de CIN est déjà enregistré.");
                    }
                });
            }
            chercheur.setCin(cin);
        }

        // Un seul directeur à la fois
        if (dto.getDirecteur() != null) {
            chercheur.setDirecteur(dto.getDirecteur());
            if (dto.getDirecteur()) {
                for (Chercheur other : chercheurRepository.findByDirecteurTrue()) {
                    if (!other.getId().equals(chercheur.getId())) {
                        other.setDirecteur(false);
                    }
                }
            }
        }

        // Résolution des domaines par IDs
        if (dto.getDomaineIds() != null) { // an empty list means "remove all domains"
            Set<Domaine> domaines = new HashSet<>(domaineRepository.findAllById(dto.getDomaineIds()));
            chercheur.setDomaines(domaines);
        }
        return chercheur;
    }
}
