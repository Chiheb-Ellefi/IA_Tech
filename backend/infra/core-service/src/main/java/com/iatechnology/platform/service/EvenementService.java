package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.EvenementDTO;
import com.iatechnology.platform.entity.Evenement;
import com.iatechnology.platform.entity.PhotoEvenement;
import com.iatechnology.platform.entity.StatutEvenement;
import com.iatechnology.platform.entity.TypeEvenement;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.EvenementRepository;
import com.iatechnology.platform.util.TextUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Événements scientifiques avec galerie de photos (cahier des charges §3.8, §4.3.4). */
@Service
@RequiredArgsConstructor
@Transactional
public class EvenementService {

    private final EvenementRepository evenementRepository;

    /** Les plus récents d'abord ; les événements sans date exacte sont classés d'après leur année. */
    @Transactional(readOnly = true)
    public List<Evenement> getAllEvenements() {
        List<Evenement> all = evenementRepository.findAll();
        all.sort(Comparator.comparing(EvenementService::sortKey).reversed());
        return all;
    }

    @Transactional(readOnly = true)
    public List<Evenement> getEvenementsAVenir() {
        return getAllEvenements().stream()
                .filter(e -> e.getStatut() != StatutEvenement.TERMINE)
                .sorted(Comparator.comparing(EvenementService::sortKey))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Evenement getEvenementById(Long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evenement not found with id: " + id));
    }

    public Evenement createEvenement(EvenementDTO dto) {
        Evenement e = new Evenement();
        apply(e, dto);
        return evenementRepository.save(e);
    }

    public Evenement updateEvenement(Long id, EvenementDTO dto) {
        Evenement e = getEvenementById(id);
        apply(e, dto);
        return evenementRepository.save(e);
    }

    public void deleteEvenement(Long id) {
        evenementRepository.delete(getEvenementById(id));
    }

    private void apply(Evenement e, EvenementDTO dto) {
        String titre = TextUtil.blankToNull(dto.getTitre());
        if (titre == null) throw new ValidationException("Le titre est obligatoire.");
        if (TextUtil.blankToNull(dto.getType()) == null) throw new ValidationException("Le type est obligatoire.");
        if (dto.getDateDebut() != null && dto.getDateFin() != null && dto.getDateFin().isBefore(dto.getDateDebut())) {
            throw new ValidationException("La date de fin est antérieure à la date de début.");
        }
        e.setTitre(titre);
        e.setType(TypeEvenement.valueOf(dto.getType()));
        e.setDateDebut(dto.getDateDebut());
        e.setDateFin(dto.getDateFin());
        e.setAnnee(dto.getDateDebut() != null ? Integer.valueOf(dto.getDateDebut().getYear()) : dto.getAnnee());
        e.setLieu(TextUtil.blankToNull(dto.getLieu()));
        e.setDescription(dto.getDescription());
        e.setProgramme(dto.getProgramme());
        e.setProgrammeUrl(TextUtil.blankToNull(dto.getProgrammeUrl()));
        e.setIntervenants(dto.getIntervenants());
        e.setOrganiseParLabo(dto.getOrganiseParLabo() == null || dto.getOrganiseParLabo());
        e.setOrganisateurs(TextUtil.blankToNull(dto.getOrganisateurs()));

        // La galerie envoyée remplace l'existante (l'ordre de la liste = l'ordre d'affichage)
        e.getPhotos().clear();
        if (dto.getPhotos() != null) {
            int ordre = 0;
            for (EvenementDTO.PhotoDTO p : dto.getPhotos()) {
                if (TextUtil.blankToNull(p.getUrl()) == null) continue;
                e.getPhotos().add(new PhotoEvenement(null, e, p.getUrl(), TextUtil.blankToNull(p.getLegende()), ordre++));
            }
        }
    }

    private static LocalDate sortKey(Evenement e) {
        if (e.getDateDebut() != null) return e.getDateDebut();
        if (e.getAnnee() != null) return LocalDate.of(e.getAnnee(), 1, 1);
        return LocalDate.of(1900, 1, 1);
    }
}
