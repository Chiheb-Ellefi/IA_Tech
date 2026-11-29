package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.GabaritRapport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GabaritRapportRepository extends JpaRepository<GabaritRapport, Long> {
    Optional<GabaritRapport> findByCode(String code);
    Optional<GabaritRapport> findFirstByActifTrueOrderByIdAsc();
}
