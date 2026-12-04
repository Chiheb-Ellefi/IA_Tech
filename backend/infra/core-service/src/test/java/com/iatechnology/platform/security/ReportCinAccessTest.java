package com.iatechnology.platform.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iatechnology.platform.controller.ReportController;
import com.iatechnology.platform.entity.Campagne;
import com.iatechnology.platform.entity.RapportGenere;
import com.iatechnology.platform.repository.CampagneRepository;
import com.iatechnology.platform.repository.RapportGenereRepository;
import com.iatechnology.platform.repository.TelechargementRapportRepository;
import com.iatechnology.platform.service.AuditLogService;
import com.iatechnology.platform.service.ReportGenerationService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ReportCinAccessTest {

    private static Authentication auth(String role) {
        return new UsernamePasswordAuthenticationToken(
                "user", "pw", List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void regularAdminCannotRequestWithCinOrDownloadCinVersion() {
        RapportGenere cinVersion = RapportGenere.builder()
                .id(10L)
                .campagne(Campagne.builder().annee(2025).build())
                .version(1)
                .nature(RapportGenere.NatureRapport.PROVISOIRE)
                .format(RapportGenere.FormatRapport.DOCX)
                .nomFichier("test.docx")
                .cheminFichier("/nonexistent/test.docx")
                .avecCin(true)
                .build();

        RapportGenereRepository rapportRepo = (RapportGenereRepository) Proxy.newProxyInstance(
                RapportGenereRepository.class.getClassLoader(),
                new Class<?>[]{RapportGenereRepository.class},
                (p, m, args) -> "findById".equals(m.getName()) ? Optional.of(cinVersion) : Optional.empty()
        );

        ReportGenerationService genService = new ReportGenerationService(
                (CampagneRepository) Proxy.newProxyInstance(CampagneRepository.class.getClassLoader(),
                        new Class<?>[]{CampagneRepository.class}, (p, m, a) -> Optional.empty()),
                rapportRepo,
                (TelechargementRapportRepository) Proxy.newProxyInstance(TelechargementRapportRepository.class.getClassLoader(),
                        new Class<?>[]{TelechargementRapportRepository.class}, (p, m, a) -> null),
                null, null, null, null, null,
                new AuditLogService(null),
                new ObjectMapper()
        );

        assertThrows(AccessDeniedException.class, () -> genService.assertCanAccessVersion(10L, false));
        assertDoesNotThrow(() -> genService.assertCanAccessVersion(10L, true));
        assertThrows(AccessDeniedException.class, () -> genService.download(10L, "docx", "admin", "127.0.0.1", false));

        ReportController controller = new ReportController(null, null, null, null, null, genService);
        Authentication adminAuth = auth("ADMIN");

        assertThrows(AccessDeniedException.class, () -> controller.getPreview(2025, true, adminAuth));
        assertThrows(AccessDeniedException.class, () -> controller.generateReport(2025, "docx", false, true, adminAuth));
        assertThrows(AccessDeniedException.class, () -> controller.exportTableCsv(2025, "corps_a", true, adminAuth));
        assertThrows(AccessDeniedException.class, () -> controller.downloadReport(10L, "docx", adminAuth, null));
    }
}
