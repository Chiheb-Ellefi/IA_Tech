package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.ReglesRapport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReglesRapportRepository extends JpaRepository<ReglesRapport, String> {
}
