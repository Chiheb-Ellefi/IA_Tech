package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Campagne;
import com.iatechnology.platform.entity.StatutCampagne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CampagneRepository extends JpaRepository<Campagne, Long> {

    Optional<Campagne> findByAnnee(Integer annee);

    List<Campagne> findByStatut(StatutCampagne statut);

    List<Campagne> findAllByOrderByAnneeDesc();
}
