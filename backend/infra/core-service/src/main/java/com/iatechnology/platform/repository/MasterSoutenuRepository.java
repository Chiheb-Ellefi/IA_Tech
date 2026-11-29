package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.MasterSoutenu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MasterSoutenuRepository extends JpaRepository<MasterSoutenu, Long> {
    
}
