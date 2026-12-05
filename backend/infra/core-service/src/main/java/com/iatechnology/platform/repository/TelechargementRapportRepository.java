package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.TelechargementRapport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TelechargementRapportRepository extends JpaRepository<TelechargementRapport, Long> {
    List<TelechargementRapport> findByRapportGenereIdOrderByTelechargeLeDesc(Long rapportGenereId);

    List<TelechargementRapport> findByRapportGenereCampagneAnneeOrderByTelechargeLeDesc(int annee);
}
