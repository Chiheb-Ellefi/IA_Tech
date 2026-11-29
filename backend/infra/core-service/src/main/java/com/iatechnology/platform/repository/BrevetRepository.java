package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Brevet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BrevetRepository extends JpaRepository<Brevet, Long> {

    List<Brevet> findByAnnee(Integer annee);

    List<Brevet> findAllByOrderByAnneeDesc();
}
