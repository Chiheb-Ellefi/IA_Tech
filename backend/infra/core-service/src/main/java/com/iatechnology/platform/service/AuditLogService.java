package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.AuditLog;
import com.iatechnology.platform.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public void logAction(String action, String entityName, String username) {
        logAction(action, entityName, username, null);
    }

    public void logAction(String action, String entityName, String username, String details) {
        AuditLog log = AuditLog.builder()
                .action(action)
                .entityName(entityName)
                .username(username)
                .timestamp(LocalDateTime.now())
                .details(details)
                .build();
        auditLogRepository.save(log);
    }

    /** Utilisateur connecté, pour les journaux écrits hors de LoggingAspect. */
    public static String currentUser() {
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())
                ? auth.getName() : "System/Anonymous";
    }
}
