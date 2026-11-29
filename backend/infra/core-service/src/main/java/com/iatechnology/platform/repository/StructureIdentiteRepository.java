package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.StructureIdentite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StructureIdentiteRepository extends JpaRepository<StructureIdentite, Long> {
}
