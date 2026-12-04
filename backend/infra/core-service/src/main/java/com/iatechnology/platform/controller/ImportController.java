package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.ImportResult;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.service.ImportService;
import com.iatechnology.platform.util.ExcelUtil;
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
import java.io.InputStream;
import java.util.Locale;

/**
 * POST /api/admin/import/{type}  (multipart, champ "file", CSV ou Excel .xlsx/.xls, RA-15)
 * type : membres | publications | theses | masters | evenements | conventions | projets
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
            throw new ValidationException("Le fichier est vide ou absent.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        boolean isExcel = name.endsWith(".xlsx") || name.endsWith(".xls");
        try (InputStream stream = isExcel ? ExcelUtil.toCsvStream(file.getInputStream()) : file.getInputStream()) {
            switch (type) {
                case "membres":
                    return ResponseEntity.ok(importService.importMembres(stream));
                case "publications":
                    return ResponseEntity.ok(importService.importPublications(stream));
                case "theses":
                    return ResponseEntity.ok(importService.importTheses(stream));
                case "masters":
                    return ResponseEntity.ok(importService.importMasters(stream));
                case "evenements":
                    return ResponseEntity.ok(importService.importEvenements(stream));
                case "conventions":
                    return ResponseEntity.ok(importService.importConventions(stream));
                case "projets":
                    return ResponseEntity.ok(importService.importProjets(stream));
                default:
                    throw new ValidationException("Type d'import inconnu : " + type
                            + " (membres, publications, theses, masters, evenements, conventions, projets)");
            }
        }
    }
}
