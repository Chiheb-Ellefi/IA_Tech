package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.EtudiantDTO;
import com.iatechnology.platform.entity.Doctorant;
import com.iatechnology.platform.entity.Masterien;
import com.iatechnology.platform.service.EtudiantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Doctorants et étudiants en mastère.
 * Public : GET /api/public/doctorants|masteriens (sans CIN ni e-mail).
 * ADMIN  : /api/admin/doctorants|masteriens (lecture complète avec CIN, création, modification, suppression).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class EtudiantController {

    private final EtudiantService etudiantService;

    // ─── PUBLIC ─────────────────────────────────────────────────────────────
    @GetMapping("/public/doctorants")
    public ResponseEntity<List<Doctorant>> getDoctorants() {
        return ResponseEntity.ok(etudiantService.getAllDoctorants());
    }

    @GetMapping("/public/doctorants/{id}")
    public ResponseEntity<Doctorant> getDoctorant(@PathVariable("id") Long id) {
        return ResponseEntity.ok(etudiantService.getDoctorantById(id));
    }

    @GetMapping("/public/masteriens")
    public ResponseEntity<List<Masterien>> getMasteriens() {
        return ResponseEntity.ok(etudiantService.getAllMasteriens());
    }

    @GetMapping("/public/masteriens/{id}")
    public ResponseEntity<Masterien> getMasterien(@PathVariable("id") Long id) {
        return ResponseEntity.ok(etudiantService.getMasterienById(id));
    }

    // ─── ADMIN : doctorants ─────────────────────────────────────────────────
    @GetMapping("/admin/doctorants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EtudiantDTO> getDoctorantAdmin(@PathVariable("id") Long id) {
        return ResponseEntity.ok(etudiantService.getDoctorantAdmin(id));
    }

    @PostMapping("/admin/doctorants")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Doctorant> createDoctorant(@RequestBody EtudiantDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(etudiantService.createDoctorant(dto));
    }

    @PutMapping("/admin/doctorants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Doctorant> updateDoctorant(@PathVariable("id") Long id, @RequestBody EtudiantDTO dto) {
        return ResponseEntity.ok(etudiantService.updateDoctorant(id, dto));
    }

    @DeleteMapping("/admin/doctorants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteDoctorant(@PathVariable("id") Long id) {
        etudiantService.deleteDoctorant(id);
        return ResponseEntity.noContent().build();
    }

    // ─── ADMIN : mastériens ─────────────────────────────────────────────────
    @GetMapping("/admin/masteriens/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EtudiantDTO> getMasterienAdmin(@PathVariable("id") Long id) {
        return ResponseEntity.ok(etudiantService.getMasterienAdmin(id));
    }

    @PostMapping("/admin/masteriens")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Masterien> createMasterien(@RequestBody EtudiantDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(etudiantService.createMasterien(dto));
    }

    @PutMapping("/admin/masteriens/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Masterien> updateMasterien(@PathVariable("id") Long id, @RequestBody EtudiantDTO dto) {
        return ResponseEntity.ok(etudiantService.updateMasterien(id, dto));
    }

    @DeleteMapping("/admin/masteriens/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMasterien(@PathVariable("id") Long id) {
        etudiantService.deleteMasterien(id);
        return ResponseEntity.noContent().build();
    }
}
