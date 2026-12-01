package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.PublicationDTO;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.Publication;
import com.iatechnology.platform.entity.StatutPublication;
import com.iatechnology.platform.entity.User;
import com.iatechnology.platform.repository.ChercheurRepository;
import com.iatechnology.platform.repository.PublicationRepository;
import com.iatechnology.platform.service.PublicationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Espace du chercheur (§4.2) : sa fiche et ses publications. Le compte est relié à la fiche par l'adresse e-mail.
 * Ses publications sont soumises à validation : seul un administrateur les publie.
 */
@RestController
@RequestMapping("/api/chercheur/moi")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CHERCHEUR')")
@Transactional
public class EspaceChercheurController {

    private final ChercheurRepository chercheurs;
    private final PublicationRepository publications;
    private final PublicationService publicationService;

    public record Fiche(String telephone, String bureau, String specialite, String biographie, String photo,
                        String orcid, String googleScholarUrl, String researchGateUrl, String linkedinUrl) {}

    @GetMapping
    public Chercheur moi(Authentication auth) {
        return fiche(auth);
    }

    /** Seuls ces champs sont modifiables par le chercheur ; grade, statut, CIN… restent à l'administration. */
    @PutMapping
    public Chercheur modifier(@RequestBody Fiche f, Authentication auth) {
        Chercheur c = fiche(auth);
        c.setTelephone(limit(f.telephone(), 20));
        c.setBureau(limit(f.bureau(), 50));
        c.setSpecialite(limit(f.specialite(), 150));
        c.setBiographie(f.biographie());
        c.setPhoto(limit(f.photo(), 500));
        c.setOrcid(limit(f.orcid(), 30));
        c.setGoogleScholarUrl(limit(f.googleScholarUrl(), 300));
        c.setResearchGateUrl(limit(f.researchGateUrl(), 300));
        c.setLinkedinUrl(limit(f.linkedinUrl(), 300));
        return chercheurs.save(c);
    }

    @GetMapping("/publications")
    @Transactional(readOnly = true)
    public List<Publication> mesPublications(Authentication auth) {
        return publications.findByChercheurs_Id(fiche(auth).getId());
    }

    @PostMapping("/publications")
    public Publication proposer(@RequestBody PublicationDTO dto, Authentication auth) {
        return publicationService.createPublication(prepare(dto, fiche(auth)));
    }

    /** Une publication déjà publiée n'est plus modifiable que par l'administration. */
    @PutMapping("/publications/{id}")
    public Publication modifierPublication(@PathVariable("id") Long id, @RequestBody PublicationDTO dto,
                                           Authentication auth) {
        Chercheur me = fiche(auth);
        Publication existing = publicationService.getPublicationById(id);
        if (existing.getChercheurs().stream().noneMatch(c -> c.getId().equals(me.getId()))) {
            throw new AccessDeniedException("Vous n'êtes pas auteur de cette publication.");
        }
        if (existing.estPubliee()) {
            throw new AccessDeniedException("Publication déjà publiée : demandez la modification à l'administration.");
        }
        return publicationService.updatePublication(id, prepare(dto, me));
    }

    private static PublicationDTO prepare(PublicationDTO dto, Chercheur me) {
        dto.setStatut("BROUILLON".equals(dto.getStatut()) ? StatutPublication.BROUILLON.name() : StatutPublication.SOUMIS.name());
        Set<Long> ids = dto.getChercheurIds() == null ? new HashSet<>() : new HashSet<>(dto.getChercheurIds());
        ids.add(me.getId());
        dto.setChercheurIds(ids);
        // Ces champs comptent dans le rapport d'activité : ils sont vérifiés par l'administration.
        dto.setEstImpactee(false);
        dto.setIndexation(null);
        return dto;
    }

    private Chercheur fiche(Authentication auth) {
        String email = ((User) auth.getPrincipal()).getEmail();
        return chercheurs.findAll().stream()
                .filter(c -> c.getEmail() != null && c.getEmail().equalsIgnoreCase(email))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Aucune fiche chercheur avec l'adresse " + email + ". Demandez à l'administration de la renseigner."));
    }

    private static String limit(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        return v.length() > max ? v.substring(0, max) : v;
    }
}
