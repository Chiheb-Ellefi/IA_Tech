package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.ImportResult;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.service.ImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * POST /api/admin/import/{type}  (multipart, champ "file")
 * type : membres | publications | theses | masters | evenements
 */
@RestController
@RequestMapping("/api/admin/import")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ImportController {

    private final ImportService importService;

    @PostMapping("/{type}")
    public ResponseEntity<ImportResult> importCsv(@PathVariable("type") String type,
                                                  @RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("Le fichier CSV est vide ou absent.");
        }
        switch (type) {
            case "membres":
                return ResponseEntity.ok(importService.importMembres(file.getInputStream()));
            case "publications":
                return ResponseEntity.ok(importService.importPublications(file.getInputStream()));
            case "theses":
                return ResponseEntity.ok(importService.importTheses(file.getInputStream()));
            case "masters":
                return ResponseEntity.ok(importService.importMasters(file.getInputStream()));
            case "evenements":
                return ResponseEntity.ok(importService.importEvenements(file.getInputStream()));
            case "conventions":
                return ResponseEntity.ok(importService.importConventions(file.getInputStream()));
            case "projets":
                return ResponseEntity.ok(importService.importProjets(file.getInputStream()));
            default:
                throw new ValidationException("Type d'import inconnu : " + type
                        + " (membres, publications, theses, masters, evenements, conventions, projets)");
        }
    }
}
