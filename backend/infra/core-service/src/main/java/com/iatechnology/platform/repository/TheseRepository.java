package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.These;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TheseRepository extends JpaRepository<These, Long> {
    
}
