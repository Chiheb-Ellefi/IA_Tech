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

    // ─── PAGINATION CÔTÉ SERVEUR (§5.2.1) ──────────────────────────────────

    /** Page de publications publiées, filtrées et triées par la base de données. */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> searchPage(String q, String type, Integer annee, Long axe, Long auteur,
                                                    List<Long> ids, String tri, int page, int taille) {
        org.springframework.data.jpa.domain.Specification<Publication> spec = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> where = new java.util.ArrayList<>();
            where.add(cb.or(cb.isNull(root.get("statut")), cb.equal(root.get("statut"), StatutPublication.PUBLIE)));
            if (q != null) {
                for (String word : q.toLowerCase(java.util.Locale.ROOT).trim().split("\\s+")) {
                    if (word.isEmpty()) continue;
                    String like = "%" + word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                    where.add(cb.or(
                            cb.like(cb.lower(root.<String>get("titre")), like, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.<String>get("motsCles"), "")), like, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.<String>get("venue"), "")), like, '\\'),
                            cb.like(cb.lower(cb.coalesce(root.<String>get("auteursTexte"), "")), like, '\\')));
                }
            }
            if (type != null && !type.isBlank()) where.add(cb.equal(root.get("type"), TypePublication.valueOf(type)));
            if (annee != null) where.add(cb.equal(root.get("annee"), annee));
            if (axe != null) where.add(cb.equal(root.get("domaine").get("id"), axe));
            if (auteur != null) {
                where.add(cb.equal(root.join("chercheurs").get("id"), auteur));
                query.distinct(true);
            }
            if (ids != null) where.add(ids.isEmpty() ? cb.disjunction() : root.get("id").in(ids));
            return cb.and(where.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        org.springframework.data.domain.Sort sort = switch (tri == null ? "" : tri) {
            case "titre" -> org.springframework.data.domain.Sort.by("titre");
            case "ancien" -> org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Order.asc("annee").nullsLast(),
                    org.springframework.data.domain.Sort.Order.asc("id"));
            default -> org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Order.desc("annee").nullsLast(),
                    org.springframework.data.domain.Sort.Order.desc("id"));
        };
        int size = Math.min(Math.max(taille, 1), 1000);
        org.springframework.data.domain.Page<Publication> result = publicationRepository.findAll(spec,
                org.springframework.data.domain.PageRequest.of(Math.max(page, 0), size, sort));
        return java.util.Map.of("contenu", result.getContent(), "total", result.getTotalElements());
    }

    /** Valeurs des filtres : années et auteurs internes ayant au moins une publication publiée. */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> facets() {
        List<Publication> all = getAllPublications();
        List<Integer> years = all.stream().map(Publication::getAnnee).filter(java.util.Objects::nonNull)
                .distinct().sorted(java.util.Comparator.reverseOrder()).toList();
        java.util.Map<Long, String> authors = new java.util.TreeMap<>();
        all.forEach(p -> p.getChercheurs().forEach(c -> authors.put(c.getId(), c.getNom() + " " + c.getPrenom())));
        List<java.util.Map<String, Object>> auteurs = authors.entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByValue())
                .map(e -> java.util.Map.<String, Object>of("id", e.getKey(), "nom", e.getValue()))
                .toList();
        return java.util.Map.of("annees", years, "auteurs", auteurs);
    }

    // ─── MAPPER ─────────────────────────────────────────────────────────────

    private Publication mapDtoToEntity(PublicationDTO dto, Publication publication) {
        publication.setTitre(dto.getTitre());
        if (dto.getStatut() != null && !dto.getStatut().isBlank()) {
            publication.setStatut(StatutPublication.valueOf(dto.getStatut()));
        }
        publication.setResume(dto.getResume());
        publication.setResumeGenere(Boolean.TRUE.equals(dto.getResumeGenere()) && dto.getResume() != null && !dto.getResume().isBlank());
        publication.setDatePublication(dto.getDatePublication());
        publication.setType(dto.getType());
        publication.setDoi(dto.getDoi());
        publication.setCitations(dto.getCitations() == null || dto.getCitations() < 0 ? null : dto.getCitations());
        publication.setFichierUrl(dto.getFichierUrl());
        if (dto.getDocumentId() != null) {
            publication.setDocumentId(dto.getDocumentId());
        }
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
