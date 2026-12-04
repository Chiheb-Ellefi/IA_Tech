package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.repository.*;
import com.iatechnology.platform.security.CinCrypto;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChercheurActivityServiceTest {

    @BeforeAll
    static void initCrypto() {
        CinCrypto.init("test-only-cin-encryption-key-0123456789");
    }

    @Test
    void generatesPdfAndDocxWithoutCin() throws Exception {
        Chercheur c = new Chercheur();
        c.setId(1L);
        c.setNom("Bahroun");
        c.setPrenom("Sahbi");
        c.setGrade("Maître de Conférences");
        c.setCin("07049377");

        Publication pub = new Publication();
        pub.setId(10L);
        pub.setTitre("Video Watermarking via Deep Learning");
        pub.setAnnee(2025);
        pub.setStatut(StatutPublication.PUBLIE);
        pub.setVenue("Signal Processing");
        pub.setClassement("Q1");

        Publication draft = new Publication();
        draft.setId(11L);
        draft.setTitre("Unpublished Draft");
        draft.setAnnee(2025);
        draft.setStatut(StatutPublication.BROUILLON);

        Doctorant doc = new Doctorant();
        doc.setNom("Ajel");
        doc.setPrenom("Salwa");
        doc.setStatut(StatutEtudiant.EN_COURS);
        doc.setSujetThese("IA et vision");
        doc.setCin("13477383");

        PublicationRepository pubRepo = listRepo(PublicationRepository.class, List.of(pub, draft));
        DoctorantRepository docRepo = listRepo(DoctorantRepository.class, List.of(doc));
        MasterienRepository masRepo = listRepo(MasterienRepository.class, List.of());
        ProjetRepository projRepo = listRepo(ProjetRepository.class, List.of());
        HabilitationRepository habRepo = listRepo(HabilitationRepository.class, List.of());

        ChercheurActivityService service = new ChercheurActivityService(pubRepo, docRepo, masRepo, projRepo, habRepo);

        ChercheurActivityService.ActivityFile docxFile = service.generate(c, 2025, "docx");
        assertTrue(docxFile.filename().endsWith(".docx"));
        try (XWPFDocument opened = new XWPFDocument(new ByteArrayInputStream(docxFile.bytes()))) {
            String text = String.join("\n", opened.getParagraphs().stream().map(XWPFParagraph::getText).toList());
            assertTrue(text.contains("Video Watermarking via Deep Learning"));
            assertFalse(text.contains("Unpublished Draft"));
            assertTrue(text.contains("Salwa Ajel"));
            assertFalse(text.contains("07049377"), "CIN chercheur ne doit jamais apparaître");
            assertFalse(text.contains("13477383"), "CIN doctorant ne doit jamais apparaître");
        }

        ChercheurActivityService.ActivityFile pdfFile = service.generate(c, 2025, "pdf");
        assertTrue(pdfFile.filename().endsWith(".pdf"));
        assertTrue(pdfFile.bytes().length > 200);
    }

    @SuppressWarnings("unchecked")
    private static <T, R> R listRepo(Class<R> repoClass, List<T> data) {
        return (R) Proxy.newProxyInstance(
                repoClass.getClassLoader(),
                new Class<?>[]{repoClass},
                (p, m, args) -> m.getReturnType() == List.class ? data : Set.of()
        );
    }
}
