package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.MasterSoutenu;
import com.iatechnology.platform.entity.These;
import com.iatechnology.platform.repository.MasterSoutenuRepository;
import com.iatechnology.platform.repository.TheseRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Thèses (F13) et mastères (F14) soutenus : lecture et suppression. La saisie est faite par l'import
 *  ou, plus tard, par le module « rapport d'activité ». */
@Service
@RequiredArgsConstructor
@Transactional
public class SoutenanceService {

    private final TheseRepository theseRepository;
    private final MasterSoutenuRepository masterSoutenuRepository;

    @Transactional(readOnly = true)
    public List<These> getAllTheses() {
        List<These> all = theseRepository.findAll();
        all.sort(Comparator.comparing((These t) -> t.getAnneeSoutenance() == null ? 0 : t.getAnneeSoutenance()).reversed());
        return all;
    }

    @Transactional(readOnly = true)
    public List<MasterSoutenu> getAllMastersSoutenus() {
        List<MasterSoutenu> all = masterSoutenuRepository.findAll();
        all.sort(Comparator.comparing((MasterSoutenu m) -> m.getAnneeSoutenance() == null ? 0 : m.getAnneeSoutenance()).reversed());
        return all;
    }

    public void deleteThese(Long id) {
        These t = theseRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("These not found with id: " + id));
        theseRepository.delete(t);
    }

    public void deleteMasterSoutenu(Long id) {
        MasterSoutenu m = masterSoutenuRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("MasterSoutenu not found with id: " + id));
        masterSoutenuRepository.delete(m);
    }
}
