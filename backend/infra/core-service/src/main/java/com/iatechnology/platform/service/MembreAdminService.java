package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.MembreAdminView;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.repository.ChercheurRepository;
import com.iatechnology.platform.repository.DoctorantRepository;
import com.iatechnology.platform.repository.MasterienRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Vue unifiée de tous les membres pour l'administrateur (CIN inclus) et export CSV (cahier §4.3.2). */
@Service
@RequiredArgsConstructor
public class MembreAdminService {

    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;

    @Transactional(readOnly = true)
    public List<MembreAdminView> listAll() {
        List<MembreAdminView> out = new ArrayList<>();
        for (Chercheur c : chercheurRepository.findAll()) {
            Etablissement e = c.getEtablissement();
            out.add(MembreAdminView.builder()
                    .type(c.getCategorie().name()).id(c.getId()).nom(c.getNom()).prenom(c.getPrenom())
                    .cin(c.getCin()).grade(c.getGrade()).corps(c.getCorps()).statut(c.getStatut().name())
                    .etablissement(e == null ? null : e.getNom()).universite(e == null ? null : e.getUniversite())
                    .email(c.getEmail()).build());
        }
        for (Doctorant d : doctorantRepository.findAll()) {
            out.add(studentView("DOCTORANT", d));
        }
        for (Masterien m : masterienRepository.findAll()) {
            out.add(studentView("MASTERIEN", m));
        }
        out.sort(Comparator.comparing((MembreAdminView v) -> v.getNom().toLowerCase())
                .thenComparing(v -> v.getPrenom().toLowerCase()));
        return out;
    }

    private MembreAdminView studentView(String type, Etudiant s) {
        Etablissement e = s.getEtablissement();
        return MembreAdminView.builder()
                .type(type).id(s.getId()).nom(s.getNom()).prenom(s.getPrenom()).cin(s.getCin())
                .statut(s.getStatut().name())
                .etablissement(e == null ? null : e.getNom()).universite(e == null ? null : e.getUniversite())
                .email(s.getEmail()).build();
    }

    /** CSV ';' UTF-8 avec BOM (s'ouvre correctement dans Excel). Réservé à l'administrateur : contient les CIN. */
    @Transactional(readOnly = true)
    public String exportCsv() {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("categorie;grade;corps;nom;prenom;cin;statut;etablissement;universite;email\n");
        for (MembreAdminView v : listAll()) {
            sb.append(cell(v.getType())).append(';').append(cell(v.getGrade())).append(';').append(cell(v.getCorps()))
              .append(';').append(cell(v.getNom())).append(';').append(cell(v.getPrenom())).append(';').append(cell(v.getCin()))
              .append(';').append(cell(v.getStatut())).append(';').append(cell(v.getEtablissement()))
              .append(';').append(cell(v.getUniversite())).append(';').append(cell(v.getEmail())).append('\n');
        }
        return sb.toString();
    }

    private static String cell(String s) {
        if (s == null) return "";
        // neutralise les formules Excel (= + - @) et échappe les guillemets
        String safe = s;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
