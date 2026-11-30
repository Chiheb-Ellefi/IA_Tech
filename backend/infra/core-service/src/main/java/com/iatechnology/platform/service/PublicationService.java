package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.StatutPublication;
import com.iatechnology.platform.dto.PublicationDTO;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.Domaine;
import com.iatechnology.platform.entity.IndexationPublication;
import com.iatechnology.platform.entity.Publication;
import com.iatechnology.platform.entity.Publication.TypePublication;
import com.iatechnology.platform.repository.ChercheurRepository;
import com.iatechnology.platform.repository.DomaineRepository;
import com.iatechnology.platform.repository.PublicationRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class PublicationService {

    private final PublicationRepository publicationRepository;
    private final DomaineRepository domaineRepository;
    private final ChercheurRepository chercheurRepository;
    private final AuditLogService auditLogService;

    // ─── READ ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Publication> getAllPublications() {
        return published(publicationRepository.findAll());
    }

    /** Administration : brouillons et soumissions compris. */
    @Transactional(readOnly = true)
    public List<Publication> getAllForAdmin() {
        return publicationRepository.findAll();
    }

    /** Un brouillon est introuvable pour le public. */
    @Transactional(readOnly = true)
    public Publication getPublished(Long id) {
        Publication pub = getPublicationById(id);
        if (!pub.estPubliee()) {
            throw new EntityNotFoundException("Publication not found with id: " + id);
        }
        return pub;
    }

    public Publication changeStatus(Long id, StatutPublication statut) {
        Publication publication = getPublicationById(id);
        publication.setStatut(statut);
        auditLogService.logAction("STATUT", "Publication#" + id, AuditLogService.currentUser(), statut.name());
        return publicationRepository.save(publication);
    }

    private static List<Publication> published(List<Publication> publications) {
        return publications.stream().filter(Publication::estPubliee).toList();
    }

    @Transactional(readOnly = true)
    public Publication getPublicationById(Long id) {
        Publication pub = publicationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Publication not found with id: " + id));
        return pub;
    }

    // ─── CREATE ─────────────────────────────────────────────────────────────

    public Publication createPublication(PublicationDTO dto) {
        Publication publication = mapDtoToEntity(dto, new Publication());
        return publicationRepository.save(publication);
    }

    // ─── UPDATE ─────────────────────────────────────────────────────────────

    public Publication updatePublication(Long id, PublicationDTO dto) {
        Publication existing = getPublicationById(id);
        mapDtoToEntity(dto, existing);
        return publicationRepository.save(existing);
    }

    // ─── DELETE ─────────────────────────────────────────────────────────────

    public void deletePublication(Long id) {
        Publication publication = getPublicationById(id);
        publicationRepository.delete(publication);
    }

    // ─── SEARCH ─────────────────────────────────────────────────────────────



    @Transactional(readOnly = true)
    public List<Publication> searchByMotCle(String motCle) {
        return published(publicationRepository.findByMotsClesContainingIgnoreCase(motCle));
    }

    @Transactional(readOnly = true)
    public List<Publication> searchByTitre(String titre) {
        return published(publicationRepository.findByTitreContainingIgnoreCase(titre));
    }

    @Transactional(readOnly = true)
    public List<Publication> getByDomaine(Long domaineId) {
        return published(publicationRepository.findByDomaineId(domaineId));
    }

    @Transactional(readOnly = true)
    public List<Publication> getByChercheur(Long chercheurId) {
        return published(publicationRepository.findByChercheurs_Id(chercheurId));
    }

    @Transactional(readOnly = true)
    public List<Publication> getByType(TypePublication type) {
        return published(publicationRepository.findByType(type));
    }

    // ─── MAPPER ─────────────────────────────────────────────────────────────

    private Publication mapDtoToEntity(PublicationDTO dto, Publication publication) {
        publication.setTitre(dto.getTitre());
        if (dto.getStatut() != null && !dto.getStatut().isBlank()) {
            publication.setStatut(StatutPublication.valueOf(dto.getStatut()));
        }
        publication.setResume(dto.getResume());
        publication.setDatePublication(dto.getDatePublication());
        publication.setType(dto.getType());
        publication.setDoi(dto.getDoi());
        publication.setFichierUrl(dto.getFichierUrl());
        publication.setMotsCles(dto.getMotsCles());
        publication.setVenue(dto.getVenue());
        publication.setAnnee(dto.getAnnee());
        publication.setIndexation(dto.getIndexation() == null || dto.getIndexation().isBlank()
                ? null : IndexationPublication.valueOf(dto.getIndexation()));
        publication.setEstImpactee(Boolean.TRUE.equals(dto.getEstImpactee()));
        publication.setClassement(dto.getClassement());
        publication.setSourceClassement(dto.getSourceClassement());
        publication.setEditeur(dto.getEditeur());
        publication.setAuteursTexte(dto.getAuteursTexte());
        // Keep the year in step with the full date when only the date is provided
        if (publication.getAnnee() == null && dto.getDatePublication() != null) {
            publication.setAnnee(dto.getDatePublication().getYear());
        }

        // Résolution du domaine
        if (dto.getDomaineId() != null) {
            Domaine domaine = domaineRepository.findById(dto.getDomaineId())
                    .orElseThrow(() -> new EntityNotFoundException("Domaine not found with id: " + dto.getDomaineId()));
            publication.setDomaine(domaine);
        }

        // Résolution des chercheurs
        if (dto.getChercheurIds() != null && !dto.getChercheurIds().isEmpty()) {
            Set<Chercheur> chercheurs = new HashSet<>(chercheurRepository.findAllById(dto.getChercheurIds()));
            publication.setChercheurs(chercheurs);
        }
        return publication;
    }
}
