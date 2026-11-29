package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.MasterSoutenuDTO;
import com.iatechnology.platform.dto.TheseDTO;
import com.iatechnology.platform.entity.Chercheur;
import com.iatechnology.platform.entity.Doctorant;
import com.iatechnology.platform.entity.MasterSoutenu;
import com.iatechnology.platform.entity.Masterien;
import com.iatechnology.platform.entity.These;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.ChercheurRepository;
import com.iatechnology.platform.repository.DoctorantRepository;
import com.iatechnology.platform.repository.MasterSoutenuRepository;
import com.iatechnology.platform.repository.MasterienRepository;
import com.iatechnology.platform.repository.TheseRepository;
import com.iatechnology.platform.util.TextUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Thèses (F13) et mastères (F14) soutenus.
 * Lecture publique ; création, modification et suppression réservées à ADMIN (Binôme B).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SoutenanceService {

    private final TheseRepository theseRepository;
    private final MasterSoutenuRepository masterSoutenuRepository;
    private final ChercheurRepository chercheurRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final AuditLogService auditLogService;

    // ═══════════════════════════ THÈSES ════════════════════════════════════════

    @Transactional(readOnly = true)
    public List<These> getAllTheses() {
        List<These> all = theseRepository.findAll();
        all.sort(Comparator.comparing((These t) -> t.getAnneeSoutenance() == null ? 0 : t.getAnneeSoutenance()).reversed());
        return all;
    }

    @Transactional(readOnly = true)
    public These getThese(Long id) {
        return theseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("These not found with id: " + id));
    }

    public These createThese(TheseDTO dto) {
        if (TextUtil.blankToNull(dto.getTitre()) == null) {
            throw new ValidationException("Le titre de la thèse est obligatoire.");
        }
        These t = new These();
        applyThese(t, dto);
        auditLogService.logAction("CREATE", "These", currentUser());
        return theseRepository.save(t);
    }

    public These updateThese(Long id, TheseDTO dto) {
        These t = getThese(id);
        applyThese(t, dto);
        auditLogService.logAction("UPDATE", "These:" + id, currentUser());
        return theseRepository.save(t);
    }

    public void deleteThese(Long id) {
        These t = theseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("These not found with id: " + id));
        theseRepository.delete(t);
        auditLogService.logAction("DELETE", "These:" + id, currentUser());
    }

    private void applyThese(These t, TheseDTO dto) {
        if (dto.getTitre() != null) t.setTitre(dto.getTitre());
        if (dto.getAnneeSoutenance() != null) t.setAnneeSoutenance(dto.getAnneeSoutenance());
        if (dto.getAnneePremiereInscription() != null) t.setAnneePremiereInscription(dto.getAnneePremiereInscription());
        if (dto.getSujet() != null) t.setSujet(dto.getSujet());
        if (dto.getMention() != null) t.setMention(dto.getMention());
        if (dto.getDateSoutenance() != null) t.setDateSoutenance(LocalDate.parse(dto.getDateSoutenance()));
        if (dto.getEncadrantIds() != null) {
            Set<Chercheur> encadrants = new HashSet<>();
            for (Long cid : dto.getEncadrantIds()) {
                encadrants.add(chercheurRepository.findById(cid)
                        .orElseThrow(() -> new EntityNotFoundException("Chercheur encadrant introuvable : id=" + cid)));
            }
            t.setEncadrants(encadrants);
        }
        if (dto.getDoctorantId() != null) {
            Doctorant d = doctorantRepository.findById(dto.getDoctorantId())
                    .orElseThrow(() -> new EntityNotFoundException("Doctorant introuvable : id=" + dto.getDoctorantId()));
            t.setDoctorant(d);
        }
    }

    // ═══════════════════════════ MASTÈRES SOUTENUS ═════════════════════════════

    @Transactional(readOnly = true)
    public List<MasterSoutenu> getAllMastersSoutenus() {
        List<MasterSoutenu> all = masterSoutenuRepository.findAll();
        all.sort(Comparator.comparing((MasterSoutenu m) -> m.getAnneeSoutenance() == null ? 0 : m.getAnneeSoutenance()).reversed());
        return all;
    }

    @Transactional(readOnly = true)
    public MasterSoutenu getMasterSoutenu(Long id) {
        return masterSoutenuRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MasterSoutenu not found with id: " + id));
    }

    public MasterSoutenu createMasterSoutenu(MasterSoutenuDTO dto) {
        if (TextUtil.blankToNull(dto.getSujet()) == null) {
            throw new ValidationException("Le sujet du mastère soutenu est obligatoire.");
        }
        MasterSoutenu m = new MasterSoutenu();
        applyMaster(m, dto);
        auditLogService.logAction("CREATE", "MasterSoutenu", currentUser());
        return masterSoutenuRepository.save(m);
    }

    public MasterSoutenu updateMasterSoutenu(Long id, MasterSoutenuDTO dto) {
        MasterSoutenu m = getMasterSoutenu(id);
        applyMaster(m, dto);
        auditLogService.logAction("UPDATE", "MasterSoutenu:" + id, currentUser());
        return masterSoutenuRepository.save(m);
    }

    public void deleteMasterSoutenu(Long id) {
        MasterSoutenu m = masterSoutenuRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MasterSoutenu not found with id: " + id));
        masterSoutenuRepository.delete(m);
        auditLogService.logAction("DELETE", "MasterSoutenu:" + id, currentUser());
    }

    private void applyMaster(MasterSoutenu m, MasterSoutenuDTO dto) {
        if (dto.getSujet() != null) m.setSujet(dto.getSujet());
        if (dto.getAnneeSoutenance() != null) m.setAnneeSoutenance(dto.getAnneeSoutenance());
        if (dto.getAnneePremiereInscription() != null) m.setAnneePremiereInscription(dto.getAnneePremiereInscription());
        if (dto.getMention() != null) m.setMention(dto.getMention());
        if (dto.getEncadrantIds() != null) {
            Set<Chercheur> encadrants = new HashSet<>();
            for (Long cid : dto.getEncadrantIds()) {
                encadrants.add(chercheurRepository.findById(cid)
                        .orElseThrow(() -> new EntityNotFoundException("Chercheur encadrant introuvable : id=" + cid)));
            }
            m.setEncadrants(encadrants);
        }
        if (dto.getEtudiantId() != null) {
            Masterien etudiant = masterienRepository.findById(dto.getEtudiantId())
                    .orElseThrow(() -> new EntityNotFoundException("Mastérien introuvable : id=" + dto.getEtudiantId()));
            m.setEtudiant(etudiant);
        }
    }

    // ═══════════════════════════ HELPER ════════════════════════════════════════

    private String currentUser() {
        try {
            return org.springframework.security.core.context.SecurityContextHolder
                    .getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
