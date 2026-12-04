package com.iatechnology.platform.controller;

import com.iatechnology.platform.entity.Role;
import com.iatechnology.platform.entity.User;
import com.iatechnology.platform.repository.UserRepository;
import com.iatechnology.platform.security.SignedLink;
import com.iatechnology.platform.service.ReportGenerationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

/** Téléchargement du rapport par lien signé à durée limitée (cahier des charges RA-24). */
@RestController
public class SignedReportController {

    private static final long TTL_SECONDS = 120;
    private static final Set<String> FORMATS = Set.of("", "docx", "pdf", "xlsx", "zip");

    private final SignedLink links;
    private final ReportGenerationService reports;
    private final UserRepository users;

    public SignedReportController(@Value("${app.jwt.secret}") String secret,
                                  ReportGenerationService reports, UserRepository users) {
        this.links = new SignedLink(secret);
        this.reports = reports;
        this.users = users;
    }

    @PostMapping("/api/admin/report/files/{versionId}/link")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> createLink(@PathVariable("versionId") Long versionId,
                                          @RequestParam(name = "format", defaultValue = "") String format,
                                          Authentication auth) {
        if (!FORMATS.contains(format)) {
            throw new IllegalArgumentException("Format inconnu : " + format);
        }
        boolean superAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority()));
        reports.assertCanAccessVersion(versionId, superAdmin);
        long expiresAt = Instant.now().getEpochSecond() + TTL_SECONDS;
        String email = ((User) auth.getPrincipal()).getEmail();
        String token = links.sign(new SignedLink.Claims(versionId, format, email, expiresAt));
        return Map.of("url", "/signed/report/" + token, "expiresAt", expiresAt);
    }

    @GetMapping("/api/signed/report/{token}")
    public ResponseEntity<byte[]> download(@PathVariable("token") String token, HttpServletRequest request) {
        SignedLink.Claims claims = links.verify(token, Instant.now().getEpochSecond())
                .orElseThrow(() -> new AccessDeniedException("Lien invalide ou expiré."));
        // Le droit est revérifié : un compte rétrogradé après l'émission du lien est refusé.
        User user = users.findByEmail(claims.email())
                .filter(u -> u.getRole() == Role.ADMIN || u.getRole() == Role.SUPER_ADMIN)
                .orElseThrow(() -> new AccessDeniedException("Accès refusé."));

        ReportGenerationService.DownloadResult res = reports.download(
                claims.versionId(), claims.format(), user.getUsername(), request.getRemoteAddr(),
                user.getRole() == Role.SUPER_ADMIN);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(res.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment().filename(res.filename()).build());
        headers.setCacheControl("no-store");
        return ResponseEntity.ok().headers(headers).body(res.bytes());
    }
}
