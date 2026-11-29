package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Projet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjetRepository extends JpaRepository<Projet, Long> {

    List<Projet> findByAnnee(Integer annee);

    List<Projet> findAllByOrderByAnneeDescIntituleAsc();
}
