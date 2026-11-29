package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Habilitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HabilitationRepository extends JpaRepository<Habilitation, Long> {

    List<Habilitation> findByAnnee(Integer annee);

    List<Habilitation> findByTitulaireId(Long chercheurId);
}
