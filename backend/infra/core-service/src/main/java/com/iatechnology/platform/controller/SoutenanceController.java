package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.MasterSoutenu;
import com.iatechnology.platform.entity.These;
import com.iatechnology.platform.service.SoutenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Thèses et mastères soutenus : lecture publique, suppression ADMIN. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SoutenanceController {

    private final SoutenanceService soutenanceService;

    @GetMapping("/public/theses")
    public ResponseEntity<List<These>> getTheses() {
        return ResponseEntity.ok(soutenanceService.getAllTheses());
    }

    @GetMapping("/public/masters-soutenus")
    public ResponseEntity<List<MasterSoutenu>> getMasters() {
        return ResponseEntity.ok(soutenanceService.getAllMastersSoutenus());
    }

    @DeleteMapping("/admin/theses/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteThese(@PathVariable("id") Long id) {
        soutenanceService.deleteThese(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/admin/masters-soutenus/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMaster(@PathVariable("id") Long id) {
        soutenanceService.deleteMasterSoutenu(id);
        return ResponseEntity.noContent().build();
    }
}
