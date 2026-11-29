package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.MembreAdminView;
import com.iatechnology.platform.service.MembreAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Liste unifiée de tous les membres (avec CIN) et export CSV : ADMIN uniquement. */
@RestController
@RequestMapping("/api/admin/membres")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class MembreAdminController {

    private final MembreAdminService membreAdminService;

    @GetMapping
    public ResponseEntity<List<MembreAdminView>> list() {
        return ResponseEntity.ok(membreAdminService.listAll());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        byte[] body = membreAdminService.exportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"membres-limtic.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}
