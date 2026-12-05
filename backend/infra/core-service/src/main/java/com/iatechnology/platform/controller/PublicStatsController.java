package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.CategorieMembre;
import com.iatechnology.platform.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/** Compteurs de la page d'accueil (cahier des charges §3.1). */
@RestController
@RequestMapping("/api/public/stats")
@RequiredArgsConstructor
public class PublicStatsController {

    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final PublicationRepository publicationRepository;
    private final EvenementRepository evenementRepository;
    private final DomaineRepository domaineRepository;
    private final ProjetMisEnAvantRepository projetRepository;

    @GetMapping
    public ResponseEntity<Map<String, Long>> stats() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("chercheurs", chercheurRepository.count());
        m.put("doctorants", doctorantRepository.count());
        m.put("masteriens", masterienRepository.count());
        m.put("publications", publicationRepository.countByStatutOrStatutIsNull(
                com.iatechnology.platform.entity.StatutPublication.PUBLIE));
        m.put("evenements", evenementRepository.count());
        m.put("axes", domaineRepository.count());
        m.put("projets", projetRepository.count());
        return ResponseEntity.ok(m);
    }
}
