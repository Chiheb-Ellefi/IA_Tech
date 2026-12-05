package com.iatechnology.platform.repository;

import com.iatechnology.platform.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    boolean existsByActionAndEntityNameAndDetails(String action, String entityName, String details);
}
