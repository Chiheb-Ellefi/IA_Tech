package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.EvenementDTO;
import com.iatechnology.platform.entity.Evenement;
import com.iatechnology.platform.service.EvenementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Événements : lecture publique ; écriture ADMIN ou MODERATEUR. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EvenementController {

    private final EvenementService evenementService;

    @GetMapping("/public/evenements")
    public ResponseEntity<List<Evenement>> getAll() {
        return ResponseEntity.ok(evenementService.getAllEvenements());
    }

    @GetMapping("/public/evenements/a-venir")
    public ResponseEntity<List<Evenement>> getUpcoming() {
        return ResponseEntity.ok(evenementService.getEvenementsAVenir());
    }

    @GetMapping("/public/evenements/{id}")
    public ResponseEntity<Evenement> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(evenementService.getEvenementById(id));
    }

    @PostMapping("/admin/evenements")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATEUR')")
    public ResponseEntity<Evenement> create(@RequestBody EvenementDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evenementService.createEvenement(dto));
    }

    @PutMapping("/admin/evenements/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATEUR')")
    public ResponseEntity<Evenement> update(@PathVariable("id") Long id, @RequestBody EvenementDTO dto) {
        return ResponseEntity.ok(evenementService.updateEvenement(id, dto));
    }

    @DeleteMapping("/admin/evenements/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATEUR')")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        evenementService.deleteEvenement(id);
        return ResponseEntity.noContent().build();
    }
}
