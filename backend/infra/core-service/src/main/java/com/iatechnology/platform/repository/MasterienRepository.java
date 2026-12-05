package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.Masterien;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MasterienRepository extends JpaRepository<Masterien, Long> {
    Optional<Masterien> findByCinHash(String cinHash);

    List<Masterien> findByEncadrants_Id(Long chercheurId);
}
