package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.ObtentionVegetale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ObtentionVegetaleRepository extends JpaRepository<ObtentionVegetale, Long> {

    List<ObtentionVegetale> findByAnnee(Integer annee);
}
