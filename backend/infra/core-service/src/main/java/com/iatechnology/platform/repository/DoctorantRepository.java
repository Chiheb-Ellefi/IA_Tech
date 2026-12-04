package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Doctorant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorantRepository extends JpaRepository<Doctorant, Long> {
    Optional<Doctorant> findByCinHash(String cinHash);

    List<Doctorant> findByDirecteurs_Id(Long chercheurId);
}
