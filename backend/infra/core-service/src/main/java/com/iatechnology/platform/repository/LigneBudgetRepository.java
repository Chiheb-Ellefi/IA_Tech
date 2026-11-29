package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.LigneBudget;
import com.iatechnology.platform.entity.RubriqueBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LigneBudgetRepository extends JpaRepository<LigneBudget, Long> {

    List<LigneBudget> findByCampagneIdOrderByRubrique(Long campagneId);

    List<LigneBudget> findByCampagneAnnee(Integer annee);

    Optional<LigneBudget> findByCampagneIdAndRubrique(Long campagneId, RubriqueBudget rubrique);
}
