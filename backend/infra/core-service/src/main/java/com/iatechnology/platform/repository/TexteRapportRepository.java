package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.TexteRapport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TexteRapportRepository extends JpaRepository<TexteRapport, Long> {

    Optional<TexteRapport> findByCampagneId(Long campagneId);

    Optional<TexteRapport> findByCampagneAnnee(Integer annee);
}
