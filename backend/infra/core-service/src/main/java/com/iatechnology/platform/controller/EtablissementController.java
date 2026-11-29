package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.Etablissement;
import com.iatechnology.platform.service.EtablissementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Référentiel des établissements. Lecture publique, écriture ADMIN. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EtablissementController {

    private final EtablissementService etablissementService;

    @GetMapping("/public/etablissements")
    public ResponseEntity<List<Etablissement>> getAll() {
        return ResponseEntity.ok(etablissementService.getAllEtablissements());
    }

    @PostMapping("/admin/etablissements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Etablissement> create(@Valid @RequestBody Etablissement body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(etablissementService.createEtablissement(body));
    }

    @PutMapping("/admin/etablissements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Etablissement> update(@PathVariable("id") Long id, @Valid @RequestBody Etablissement body) {
        return ResponseEntity.ok(etablissementService.updateEtablissement(id, body));
    }

    @DeleteMapping("/admin/etablissements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        etablissementService.deleteEtablissement(id);
        return ResponseEntity.noContent().build();
    }
}
