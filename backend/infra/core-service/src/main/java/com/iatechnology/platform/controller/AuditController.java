package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.AuditLog;
import com.iatechnology.platform.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Consultation du journal d'audit (cahier des charges §4.1), du plus récent au plus ancien. */
@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

    private final AuditLogRepository repository;
    private final com.iatechnology.platform.service.RappelService rappelService;

    @GetMapping
    public Map<String, Object> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                    @RequestParam(name = "taille", defaultValue = "50") int taille) {
        Page<AuditLog> result = repository.findAll(PageRequest.of(Math.max(0, page), Math.min(Math.max(1, taille), 200),
                Sort.by(Sort.Direction.DESC, "id")));
        return Map.of("contenu", result.getContent(), "total", result.getTotalElements());
    }

    /** Lance tout de suite la vérification quotidienne des relances RA-17 (démonstration, contrôle). */
    @PostMapping("/rappels")
    public Map<String, Object> rappels() {
        return Map.of("envoyes", rappelService.executer(java.time.LocalDate.now()));
    }
}
