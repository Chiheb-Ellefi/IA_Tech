package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.Etablissement;
import com.iatechnology.platform.exception.ConflictException;
import com.iatechnology.platform.repository.EtablissementRepository;
import com.iatechnology.platform.util.TextUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EtablissementService {

    private final EtablissementRepository etablissementRepository;

    @Transactional(readOnly = true)
    public List<Etablissement> getAllEtablissements() {
        List<Etablissement> all = etablissementRepository.findAll();
        all.sort((a, b) -> a.getNom().compareToIgnoreCase(b.getNom()));
        return all;
    }

    @Transactional(readOnly = true)
    public Etablissement getEtablissementById(Long id) {
        return etablissementRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Etablissement not found with id: " + id));
    }

    public Etablissement createEtablissement(Etablissement input) {
        String nom = TextUtil.blankToNull(input.getNom());
        if (nom == null) throw new com.iatechnology.platform.exception.ValidationException("Le nom est obligatoire.");
        if (etablissementRepository.findByNomIgnoreCase(nom).isPresent()) {
            throw new ConflictException("Cet établissement existe déjà.");
        }
        Etablissement e = new Etablissement();
        e.setNom(nom);
        e.setUniversite(TextUtil.blankToNull(input.getUniversite()));
        e.setVille(TextUtil.blankToNull(input.getVille()));
        return etablissementRepository.save(e);
    }

    public Etablissement updateEtablissement(Long id, Etablissement input) {
        Etablissement e = getEtablissementById(id);
        String nom = TextUtil.blankToNull(input.getNom());
        if (nom == null) throw new com.iatechnology.platform.exception.ValidationException("Le nom est obligatoire.");
        etablissementRepository.findByNomIgnoreCase(nom).ifPresent(other -> {
            if (!other.getId().equals(id)) throw new ConflictException("Cet établissement existe déjà.");
        });
        e.setNom(nom);
        e.setUniversite(TextUtil.blankToNull(input.getUniversite()));
        e.setVille(TextUtil.blankToNull(input.getVille()));
        return etablissementRepository.save(e);
    }

    public void deleteEtablissement(Long id) {
        etablissementRepository.delete(getEtablissementById(id));
    }
}
