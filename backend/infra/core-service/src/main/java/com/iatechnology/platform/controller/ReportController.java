package com.iatechnology.platform.controller;

import com.iatechnology.platform.dto.*;
import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.service.CheckService;
import com.iatechnology.platform.service.RecapService;
import com.iatechnology.platform.service.ReportDataService;
import com.iatechnology.platform.service.ReportGenerationService;
import com.iatechnology.platform.service.ReportGenerationService.DownloadResult;
import com.iatechnology.platform.service.ReportPreviewService;
import com.iatechnology.platform.service.SoutenanceService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Module Rapport d'Activité — Binôme B.
 * Tous les endpoints sous /api/admin/report/** sont réservés à ADMIN.
 *
 * F1  : GET/PUT  /api/admin/report/identite
 * Camp: CRUD     /api/admin/report/campagnes
 * F2  : GET/PUT  /api/admin/report/campagnes/{id}/texte
 * Bdg : GET/PUT  /api/admin/report/campagnes/{id}/budget
 * Conv: CRUD     /api/admin/report/conventions
 * Proj: CRUD     /api/admin/report/projets
 * Brev: CRUD     /api/admin/report/brevets
 * ObtV: CRUD     /api/admin/report/obtentions-vegetales
 * Hab : CRUD     /api/admin/report/habilitations
 * Regl: GET/PUT  /api/admin/report/regles
 * F13 : POST/PUT /api/admin/report/theses  (DELETE déjà dans SoutenanceController)
 * F14 : POST/PUT /api/admin/report/masters-soutenus
 */
@RestController
@RequestMapping("/api/admin/report")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportDataService reportDataService;
    private final SoutenanceService soutenanceService;
    private final RecapService recapService;
    private final CheckService checkService;
    private final ReportPreviewService reportPreviewService;
    private final ReportGenerationService reportGenerationService;

    // ─── Calculs, contrôles & aperçu JSON ────────────────────────────────────

    @GetMapping("/{year}/summary")
    public ResponseEntity<ReportSummaryDTO> getSummary(@PathVariable("year") int year) {
        return ResponseEntity.ok(recapService.computeSummary(year));
    }

    @GetMapping("/{year}/checks")
    public ResponseEntity<ReportChecksDTO> getChecks(@PathVariable("year") int year) {
        return ResponseEntity.ok(checkService.runChecks(year));
    }

    @GetMapping("/{year}/preview")
    public ResponseEntity<ReportPreviewDTO> getPreview(
            @PathVariable("year") int year,
            @RequestParam(name = "withCin", defaultValue = "false") boolean withCin,
            Authentication auth) {
        requireSuperAdminForCin(withCin, auth);
        return ResponseEntity.ok(reportPreviewService.buildPreview(year, withCin));
    }

    @GetMapping("/{year}/bilan-proposition")
    public ResponseEntity<java.util.Map<String, String>> getBilanProposition(@PathVariable("year") int year) {
        return ResponseEntity.ok(java.util.Map.of("bilanGlobal", recapService.proposeBilan(year)));
    }

    // ─── F1 : Identité de la structure ──────────────────────────────────────

    @GetMapping("/identite")
    public ResponseEntity<StructureIdentite> getIdentite() {
        return ResponseEntity.ok(reportDataService.getIdentite());
    }

    @PutMapping("/identite")
    public ResponseEntity<StructureIdentite> updateIdentite(@RequestBody StructureIdentiteDTO dto) {
        return ResponseEntity.ok(reportDataService.updateIdentite(dto));
    }

    // ─── Campagnes ───────────────────────────────────────────────────────────

    @GetMapping("/campagnes")
    public ResponseEntity<List<Campagne>> getCampagnes() {
        return ResponseEntity.ok(reportDataService.getAllCampagnes());
    }

    @GetMapping("/campagnes/{id}")
    public ResponseEntity<Campagne> getCampagne(@PathVariable("id") Long id) {
        return ResponseEntity.ok(reportDataService.getCampagne(id));
    }

    @GetMapping("/campagnes/annee/{annee}")
    public ResponseEntity<Campagne> getCampagneByAnnee(@PathVariable("annee") Integer annee) {
        return ResponseEntity.ok(reportDataService.getCampagneByAnnee(annee));
    }

    @PostMapping("/campagnes")
    public ResponseEntity<Campagne> createCampagne(@RequestBody CampagneDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createCampagne(dto));
    }

    @PutMapping("/campagnes/{id}")
    public ResponseEntity<Campagne> updateCampagne(@PathVariable("id") Long id, @RequestBody CampagneDTO dto) {
        return ResponseEntity.ok(reportDataService.updateCampagne(id, dto));
    }

    @DeleteMapping("/campagnes/{id}")
    public ResponseEntity<Void> deleteCampagne(@PathVariable("id") Long id) {
        reportDataService.deleteCampagne(id);
        return ResponseEntity.noContent().build();
    }

    // ─── F2 : Texte du rapport ───────────────────────────────────────────────

    @GetMapping("/campagnes/{id}/texte")
    public ResponseEntity<TexteRapport> getTexte(@PathVariable("id") Long id) {
        return ResponseEntity.ok(reportDataService.getTexteByCampagne(id));
    }

    @PutMapping("/campagnes/{id}/texte")
    public ResponseEntity<TexteRapport> upsertTexte(@PathVariable("id") Long id,
                                                    @RequestBody TexteRapportDTO dto) {
        dto.setCampagneId(id);
        return ResponseEntity.ok(reportDataService.upsertTexte(dto));
    }

    // ─── Budget ──────────────────────────────────────────────────────────────

    @GetMapping("/campagnes/{id}/budget")
    public ResponseEntity<List<LigneBudget>> getBudget(@PathVariable("id") Long id) {
        return ResponseEntity.ok(reportDataService.getBudget(id));
    }

    @PutMapping("/campagnes/{id}/budget")
    public ResponseEntity<LigneBudget> upsertLigneBudget(@PathVariable("id") Long id,
                                                         @RequestBody LigneBudgetDTO dto) {
        dto.setCampagneId(id);
        return ResponseEntity.ok(reportDataService.upsertLigneBudget(dto));
    }

    @DeleteMapping("/budget/{ligneId}")
    public ResponseEntity<Void> deleteLigneBudget(@PathVariable("ligneId") Long ligneId) {
        reportDataService.deleteLigneBudget(ligneId);
        return ResponseEntity.noContent().build();
    }

    // ─── Conventions ─────────────────────────────────────────────────────────

    @GetMapping("/conventions")
    public ResponseEntity<List<Convention>> getConventions() {
        return ResponseEntity.ok(reportDataService.getAllConventions());
    }

    @PostMapping("/conventions")
    public ResponseEntity<Convention> createConvention(@RequestBody ConventionDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createConvention(dto));
    }

    @PutMapping("/conventions/{id}")
    public ResponseEntity<Convention> updateConvention(@PathVariable("id") Long id,
                                                      @RequestBody ConventionDTO dto) {
        return ResponseEntity.ok(reportDataService.updateConvention(id, dto));
    }

    @DeleteMapping("/conventions/{id}")
    public ResponseEntity<Void> deleteConvention(@PathVariable("id") Long id) {
        reportDataService.deleteConvention(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Projets ─────────────────────────────────────────────────────────────

    @GetMapping("/projets")
    public ResponseEntity<List<Projet>> getProjets() {
        return ResponseEntity.ok(reportDataService.getAllProjets());
    }

    @PostMapping("/projets")
    public ResponseEntity<Projet> createProjet(@RequestBody ProjetDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createProjet(dto));
    }

    @PutMapping("/projets/{id}")
    public ResponseEntity<Projet> updateProjet(@PathVariable("id") Long id,
                                              @RequestBody ProjetDTO dto) {
        return ResponseEntity.ok(reportDataService.updateProjet(id, dto));
    }

    @DeleteMapping("/projets/{id}")
    public ResponseEntity<Void> deleteProjet(@PathVariable("id") Long id) {
        reportDataService.deleteProjet(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Brevets ─────────────────────────────────────────────────────────────

    @GetMapping("/brevets")
    public ResponseEntity<List<Brevet>> getBrevets() {
        return ResponseEntity.ok(reportDataService.getAllBrevets());
    }

    @PostMapping("/brevets")
    public ResponseEntity<Brevet> createBrevet(@RequestBody BrevetDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createBrevet(dto));
    }

    @PutMapping("/brevets/{id}")
    public ResponseEntity<Brevet> updateBrevet(@PathVariable("id") Long id, @RequestBody BrevetDTO dto) {
        return ResponseEntity.ok(reportDataService.updateBrevet(id, dto));
    }

    @DeleteMapping("/brevets/{id}")
    public ResponseEntity<Void> deleteBrevet(@PathVariable("id") Long id) {
        reportDataService.deleteBrevet(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Obtentions végétales ────────────────────────────────────────────────

    @GetMapping("/obtentions-vegetales")
    public ResponseEntity<List<ObtentionVegetale>> getObtentions() {
        return ResponseEntity.ok(reportDataService.getAllObtentions());
    }

    @PostMapping("/obtentions-vegetales")
    public ResponseEntity<ObtentionVegetale> createObtention(@RequestBody ObtentionVegetaleDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createObtention(dto));
    }

    @PutMapping("/obtentions-vegetales/{id}")
    public ResponseEntity<ObtentionVegetale> updateObtention(@PathVariable("id") Long id,
                                                             @RequestBody ObtentionVegetaleDTO dto) {
        return ResponseEntity.ok(reportDataService.updateObtention(id, dto));
    }

    @DeleteMapping("/obtentions-vegetales/{id}")
    public ResponseEntity<Void> deleteObtention(@PathVariable("id") Long id) {
        reportDataService.deleteObtention(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Habilitations ───────────────────────────────────────────────────────

    @GetMapping("/habilitations")
    public ResponseEntity<List<Habilitation>> getHabilitations() {
        return ResponseEntity.ok(reportDataService.getAllHabilitations());
    }

    @PostMapping("/habilitations")
    public ResponseEntity<Habilitation> createHabilitation(@RequestBody HabilitationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportDataService.createHabilitation(dto));
    }

    @PutMapping("/habilitations/{id}")
    public ResponseEntity<Habilitation> updateHabilitation(@PathVariable("id") Long id,
                                                           @RequestBody HabilitationDTO dto) {
        return ResponseEntity.ok(reportDataService.updateHabilitation(id, dto));
    }

    @DeleteMapping("/habilitations/{id}")
    public ResponseEntity<Void> deleteHabilitation(@PathVariable("id") Long id) {
        reportDataService.deleteHabilitation(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Règles paramétrables ────────────────────────────────────────────────

    @GetMapping("/regles")
    public ResponseEntity<List<ReglesRapport>> getRegles() {
        return ResponseEntity.ok(reportDataService.getAllRegles());
    }

    @PutMapping("/regles/{cle}")
    public ResponseEntity<ReglesRapport> updateRegle(@PathVariable("cle") String cle,
                                                     @RequestBody java.util.Map<String, String> body) {
        String valeur = body.get("valeur");
        if (valeur == null) {
            throw new com.iatechnology.platform.exception.ValidationException("Le champ 'valeur' est requis.");
        }
        return ResponseEntity.ok(reportDataService.upsertRegle(cle, valeur));
    }

    // ─── F13 : Thèses soutenances (POST/PUT) ─────────────────────────────────

    @PostMapping("/theses")
    public ResponseEntity<These> createThese(@RequestBody TheseDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(soutenanceService.createThese(dto));
    }

    @PutMapping("/theses/{id}")
    public ResponseEntity<These> updateThese(@PathVariable("id") Long id, @RequestBody TheseDTO dto) {
        return ResponseEntity.ok(soutenanceService.updateThese(id, dto));
    }

    // ─── F14 : Mastères soutenus (POST/PUT) ──────────────────────────────────

    @PostMapping("/masters-soutenus")
    public ResponseEntity<MasterSoutenu> createMasterSoutenu(@RequestBody MasterSoutenuDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(soutenanceService.createMasterSoutenu(dto));
    }

    @PutMapping("/masters-soutenus/{id}")
    public ResponseEntity<MasterSoutenu> updateMasterSoutenu(@PathVariable("id") Long id,
                                                             @RequestBody MasterSoutenuDTO dto) {
        return ResponseEntity.ok(soutenanceService.updateMasterSoutenu(id, dto));
    }

    // ─── Génération, Versions, Téléchargement, CSV & Statut Campagne ────────

    @PostMapping("/{year}/generate")
    public ResponseEntity<RapportVersionDTO> generateReport(
            @PathVariable("year") int year,
            @RequestParam(name = "format", defaultValue = "docx") String format,
            @RequestParam(name = "final", defaultValue = "false") boolean isFinal,
            @RequestParam(name = "withCin", defaultValue = "false") boolean withCin,
            Authentication auth) {
        requireSuperAdminForCin(withCin, auth);
        String user = auth != null ? auth.getName() : "admin";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportGenerationService.generate(year, format, isFinal, withCin, user));
    }

    @GetMapping("/{year}/versions")
    public ResponseEntity<List<RapportVersionDTO>> listVersions(@PathVariable("year") int year) {
        return ResponseEntity.ok(reportGenerationService.listVersions(year));
    }

    @GetMapping("/{year}/downloads")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<ReportGenerationService.TelechargementDTO>> listDownloads(@PathVariable("year") int year) {
        return ResponseEntity.ok(reportGenerationService.listDownloads(year));
    }

    @GetMapping("/files/{versionId}/download")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable("versionId") Long versionId,
            @RequestParam(name = "format", required = false) String format,
            Authentication auth,
            HttpServletRequest request) {
        String user = auth != null ? auth.getName() : "admin";
        String ip = request != null ? request.getRemoteAddr() : null;
        DownloadResult res = reportGenerationService.download(versionId, format, user, ip, isSuperAdmin(auth));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(res.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment().filename(res.filename()).build());
        return ResponseEntity.ok().headers(headers).body(res.bytes());
    }

    @GetMapping("/{year}/tables/{code}.csv")
    public ResponseEntity<byte[]> exportTableCsv(
            @PathVariable("year") int year,
            @PathVariable("code") String code,
            @RequestParam(name = "withCin", defaultValue = "false") boolean withCin,
            Authentication auth) {
        requireSuperAdminForCin(withCin, auth);
        byte[] csv = reportGenerationService.exportTableCsv(year, code, withCin);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("LIMTIC_" + year + "_" + code + ".csv").build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    @PatchMapping("/campagnes/{year}/status")
    public ResponseEntity<Campagne> updateCampagneStatus(
            @PathVariable("year") int year,
            @RequestBody java.util.Map<String, String> body) {
        String statutStr = body.get("statut");
        if (statutStr == null || statutStr.isBlank()) {
            throw new com.iatechnology.platform.exception.ValidationException("Le champ 'statut' est requis.");
        }
        StatutCampagne statut;
        try {
            statut = StatutCampagne.valueOf(statutStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new com.iatechnology.platform.exception.ValidationException("Statut invalide : " + statutStr);
        }
        return ResponseEntity.ok(reportGenerationService.updateCampagneStatus(year, statut));
    }

    private static boolean isSuperAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority()));
    }

    private static void requireSuperAdminForCin(boolean withCin, Authentication auth) {
        if (withCin && !isSuperAdmin(auth)) {
            throw new AccessDeniedException("La version contenant les numéros de CIN est réservée au super-administrateur.");
        }
    }
}
