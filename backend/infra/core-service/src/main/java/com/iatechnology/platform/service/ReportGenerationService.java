package com.iatechnology.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iatechnology.platform.dto.RapportVersionDTO;
import com.iatechnology.platform.dto.ReportChecksDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO.SectionPreview;
import com.iatechnology.platform.dto.ReportPreviewDTO.TableauDetaille;
import com.iatechnology.platform.entity.Campagne;
import com.iatechnology.platform.entity.RapportGenere;
import com.iatechnology.platform.entity.RapportGenere.FormatRapport;
import com.iatechnology.platform.entity.RapportGenere.NatureRapport;
import com.iatechnology.platform.entity.StatutCampagne;
import com.iatechnology.platform.entity.TelechargementRapport;
import jakarta.persistence.EntityNotFoundException;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.CampagneRepository;
import com.iatechnology.platform.repository.RapportGenereRepository;
import com.iatechnology.platform.repository.TelechargementRapportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportGenerationService {

    private final CampagneRepository campagneRepository;
    private final RapportGenereRepository rapportGenereRepository;
    private final TelechargementRapportRepository telechargementRapportRepository;
    private final ReportPreviewService reportPreviewService;
    private final CheckService checkService;
    private final DocxReportGenerator docxGenerator;
    private final PdfReportGenerator pdfGenerator;
    private final SpreadsheetReportGenerator spreadsheetGenerator;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Value("${report.storage-dir:storage/reports/}")
    private String storageDir;

    public record DownloadResult(byte[] bytes, String filename, String contentType) {}

    public record TelechargementDTO(Long id, Long rapportId, Integer version, String nomFichier,
                                    String utilisateur, String format, java.time.LocalDateTime telechargeLe, String ip) {}

    @Transactional
    public RapportVersionDTO generate(int year, String formatStr, boolean isFinal, boolean withCin, String username) {
        FormatRapport format = parseFormat(formatStr);
        if (format == FormatRapport.ZIP) {
            throw new ValidationException("Utilisez format=docx, pdf ou xlsx pour la génération ; zip est disponible au téléchargement.");
        }

        Campagne campagne = campagneRepository.findByAnnee(year).orElseGet(() -> {
            if (isFinal) {
                throw new EntityNotFoundException("Aucune campagne trouvée pour l'année " + year);
            }
            return campagneRepository.save(Campagne.builder()
                    .annee(year)
                    .statut(StatutCampagne.PREPARATION)
                    .dateArreteBudget(LocalDate.of(year, 10, 31))
                    .creePar(username != null ? username : "system")
                    .build());
        });

        ReportChecksDTO checks = checkService.runChecks(year);
        if (isFinal) {
            if (campagne.getStatut() != StatutCampagne.CLOTUREE) {
                throw new ValidationException("Impossible de générer la version finale : la campagne " + year + " doit être CLOTUREE (statut actuel : " + campagne.getStatut() + ").");
            }
            if (!checks.isCanGenerateFinal()) {
                throw new ValidationException("Impossible de générer la version finale : " + checks.getBloquantCount() + " contrôle(s) bloquant(s) non résolu(s).");
            }
        }

        int nextVersion = rapportGenereRepository.findTopByCampagneAnneeOrderByVersionDesc(year)
                .map(r -> r.getVersion() + 1)
                .orElse(1);

        NatureRapport nature = isFinal ? NatureRapport.FINALE : NatureRapport.PROVISOIRE;
        ReportPreviewDTO preview = reportPreviewService.buildPreview(year, withCin);

        byte[] content = renderBytes(preview, checks, !isFinal, format);
        String ext = format.name().toLowerCase();
        String natureSuffix = isFinal ? "final" : "provisoire";
        String nomFichier = String.format("LIMTIC_Rapport_activite_%d_v%d_%s.%s", year, nextVersion, natureSuffix, ext);

        Path targetPath = resolveStoragePath(year, nomFichier);
        try {
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, content);
        } catch (IOException e) {
            throw new IllegalStateException("Erreur écriture fichier rapport : " + targetPath, e);
        }

        String snapshotJson = null;
        if (isFinal) {
            try {
                snapshotJson = objectMapper.writeValueAsString(preview);
            } catch (Exception e) {
                throw new IllegalStateException("Impossible de sérialiser le snapshot final", e);
            }
        }

        RapportGenere saved = rapportGenereRepository.save(RapportGenere.builder()
                .campagne(campagne)
                .version(nextVersion)
                .nature(nature)
                .format(format)
                .nomFichier(nomFichier)
                .cheminFichier(targetPath.toString())
                .taille((long) content.length)
                .sha256(sha256Hex(content))
                .avecCin(withCin)
                .snapshotJson(snapshotJson)
                .generePar(username != null ? username : "admin")
                .build());

        auditLogService.logAction("REPORT_GENERATE", "RapportGenere#" + saved.getId(),
                year + " v" + nextVersion + " " + nature + " " + format + " withCin=" + withCin);

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<TelechargementDTO> listDownloads(int year) {
        return telechargementRapportRepository.findByRapportGenereCampagneAnneeOrderByTelechargeLeDesc(year)
                .stream()
                .map(t -> new TelechargementDTO(
                        t.getId(),
                        t.getRapportGenere().getId(),
                        t.getRapportGenere().getVersion(),
                        t.getRapportGenere().getNomFichier(),
                        t.getUtilisateur(),
                        t.getFormat(),
                        t.getTelechargeLe(),
                        t.getIp()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RapportVersionDTO> listVersions(int year) {
        return rapportGenereRepository.findByCampagneAnneeOrderByVersionDescGenereLeDesc(year)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public void assertCanAccessVersion(Long versionId, boolean superAdmin) {
        RapportGenere rg = rapportGenereRepository.findById(versionId)
                .orElseThrow(() -> new EntityNotFoundException("Version de rapport introuvable : " + versionId));
        if (rg.isAvecCin() && !superAdmin) {
            throw new AccessDeniedException("La version complète avec numéros de CIN est réservée au super-administrateur.");
        }
    }

    @Transactional
    public DownloadResult download(Long versionId, String requestedFormatStr, String username, String ip) {
        return download(versionId, requestedFormatStr, username, ip, true);
    }

    @Transactional
    public DownloadResult download(Long versionId, String requestedFormatStr, String username, String ip, boolean superAdmin) {
        RapportGenere rg = rapportGenereRepository.findById(versionId)
                .orElseThrow(() -> new EntityNotFoundException("Version de rapport introuvable : " + versionId));
        if (rg.isAvecCin() && !superAdmin) {
            throw new AccessDeniedException("La version complète avec numéros de CIN est réservée au super-administrateur.");
        }

        FormatRapport reqFormat = (requestedFormatStr == null || requestedFormatStr.isBlank())
                ? rg.getFormat()
                : parseFormat(requestedFormatStr);

        int year = rg.getCampagne().getAnnee();
        boolean provisoire = rg.getNature() == NatureRapport.PROVISOIRE;
        byte[] bytes;
        String filename;
        String contentType;

        if (reqFormat == FormatRapport.ZIP) {
            ReportPreviewDTO preview = loadPreviewForVersion(rg);
            byte[] primary = readStoredOrRender(rg, preview);
            try {
                bytes = spreadsheetGenerator.generateZip(preview, primary, rg.getNomFichier());
            } catch (IOException e) {
                throw new IllegalStateException("Erreur génération archive ZIP", e);
            }
            filename = replaceExt(rg.getNomFichier(), "zip");
            contentType = "application/zip";
        } else if (reqFormat == rg.getFormat() && Files.exists(Paths.get(rg.getCheminFichier()))) {
            try {
                bytes = Files.readAllBytes(Paths.get(rg.getCheminFichier()));
            } catch (IOException e) {
                throw new IllegalStateException("Impossible de lire le fichier stocké : " + rg.getCheminFichier(), e);
            }
            filename = rg.getNomFichier();
            contentType = contentTypeFor(reqFormat);
        } else {
            ReportPreviewDTO preview = loadPreviewForVersion(rg);
            ReportChecksDTO checks = provisoire ? checkService.runChecks(year) : null;
            bytes = renderBytes(preview, checks, provisoire, reqFormat);
            filename = replaceExt(rg.getNomFichier(), reqFormat.name().toLowerCase());
            contentType = contentTypeFor(reqFormat);
        }

        telechargementRapportRepository.save(TelechargementRapport.builder()
                .rapportGenere(rg)
                .utilisateur(username != null ? username : "admin")
                .format(reqFormat.name())
                .ip(ip)
                .build());

        auditLogService.logAction("REPORT_DOWNLOAD", "RapportGenere#" + rg.getId(),
                "format=" + reqFormat + " user=" + username);

        return new DownloadResult(bytes, filename, contentType);
    }

    @Transactional(readOnly = true)
    public byte[] exportTableCsv(int year, String code, boolean withCin) {
        ReportPreviewDTO preview = reportPreviewService.buildPreview(year, withCin);
        for (SectionPreview sec : preview.getSections()) {
            if (!"TABLEAUX_DETAILLES".equals(sec.getType())) continue;
            for (TableauDetaille t : sec.getTableaux()) {
                if (code.equalsIgnoreCase(t.getCode())) {
                    return spreadsheetGenerator.generateTableCsv(t, withCin);
                }
            }
        }
        throw new EntityNotFoundException("Tableau inconnu pour export CSV : " + code);
    }

    @Transactional
    public Campagne updateCampagneStatus(int year, StatutCampagne newStatut) {
        if (newStatut == null) throw new ValidationException("Statut requis");
        Campagne c = campagneRepository.findByAnnee(year)
                .orElseThrow(() -> new EntityNotFoundException("Campagne introuvable pour l'année " + year));
        StatutCampagne old = c.getStatut();
        c.setStatut(newStatut);
        Campagne saved = campagneRepository.save(c);
        auditLogService.logAction("CAMPAGNE_STATUS", "Campagne#" + saved.getId(),
                year + " : " + old + " -> " + newStatut);
        return saved;
    }

    // ─── HELPERS ────────────────────────────────────────────────────────────────

    private byte[] renderBytes(ReportPreviewDTO preview, ReportChecksDTO checks, boolean provisoire, FormatRapport format) {
        try {
            return switch (format) {
                case DOCX -> docxGenerator.generate(preview, checks, provisoire);
                case PDF -> pdfGenerator.generate(preview, checks, provisoire);
                case XLSX -> spreadsheetGenerator.generateXlsx(preview);
                case ZIP -> throw new ValidationException("Format ZIP non supporté directement en rendu unitaire");
            };
        } catch (IOException e) {
            throw new IllegalStateException("Erreur génération " + format, e);
        }
    }

    private ReportPreviewDTO loadPreviewForVersion(RapportGenere rg) {
        if (rg.getNature() == NatureRapport.FINALE && rg.getSnapshotJson() != null) {
            try {
                return objectMapper.readValue(rg.getSnapshotJson(), ReportPreviewDTO.class);
            } catch (Exception e) {
                throw new IllegalStateException("Snapshot final illisible pour version #" + rg.getId(), e);
            }
        }
        return reportPreviewService.buildPreview(rg.getCampagne().getAnnee(), rg.isAvecCin());
    }

    private byte[] readStoredOrRender(RapportGenere rg, ReportPreviewDTO preview) {
        Path p = Paths.get(rg.getCheminFichier());
        if (Files.exists(p)) {
            try {
                return Files.readAllBytes(p);
            } catch (IOException ignored) {
            }
        }
        boolean prov = rg.getNature() == NatureRapport.PROVISOIRE;
        ReportChecksDTO checks = prov ? checkService.runChecks(rg.getCampagne().getAnnee()) : null;
        return renderBytes(preview, checks, prov, rg.getFormat());
    }

    private Path resolveStoragePath(int year, String filename) {
        Path base = Paths.get(storageDir).toAbsolutePath().normalize();
        Path resolved = base.resolve(String.valueOf(year)).resolve(filename).normalize();
        if (!resolved.startsWith(base)) {
            throw new ValidationException("Chemin de stockage invalide");
        }
        return resolved;
    }

    private static FormatRapport parseFormat(String formatStr) {
        if (formatStr == null || formatStr.isBlank()) return FormatRapport.DOCX;
        try {
            return FormatRapport.valueOf(formatStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Format non supporté : " + formatStr + " (attendus : docx, pdf, xlsx, zip)");
        }
    }

    private static String contentTypeFor(FormatRapport fmt) {
        return switch (fmt) {
            case DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case PDF -> "application/pdf";
            case XLSX -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case ZIP -> "application/zip";
        };
    }

    private static String replaceExt(String filename, String newExt) {
        int dot = filename.lastIndexOf('.');
        return (dot >= 0 ? filename.substring(0, dot) : filename) + "." + newExt;
    }

    private static String sha256Hex(byte[] data) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(data);
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    private RapportVersionDTO toDto(RapportGenere rg) {
        return RapportVersionDTO.builder()
                .id(rg.getId())
                .annee(rg.getCampagne().getAnnee())
                .version(rg.getVersion())
                .nature(rg.getNature())
                .format(rg.getFormat())
                .nomFichier(rg.getNomFichier())
                .taille(rg.getTaille())
                .sha256(rg.getSha256())
                .avecCin(rg.isAvecCin())
                .generePar(rg.getGenerePar())
                .genereLe(rg.getGenereLe())
                .build();
    }
}
