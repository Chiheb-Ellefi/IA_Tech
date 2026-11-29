package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.RapportGenere;
import com.iatechnology.platform.entity.RapportGenere.NatureRapport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RapportGenereRepository extends JpaRepository<RapportGenere, Long> {
    List<RapportGenere> findByCampagneAnneeOrderByVersionDescGenereLeDesc(Integer annee);
    Optional<RapportGenere> findTopByCampagneAnneeOrderByVersionDesc(Integer annee);
    Optional<RapportGenere> findTopByCampagneAnneeAndNatureOrderByVersionDesc(Integer annee, NatureRapport nature);
}
