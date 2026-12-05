package com.iatechnology.platform.service;

import com.iatechnology.platform.entity.*;
import com.iatechnology.platform.exception.ValidationException;
import com.iatechnology.platform.repository.*;
import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Fiche d'activité individuelle d'un chercheur (cahier des charges §17.6, RA-28).
 * Ne contient jamais de numéro de CIN et ne fait pas partie du rapport officiel.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChercheurActivityService {

    private final PublicationRepository publicationRepository;
    private final DoctorantRepository doctorantRepository;
    private final MasterienRepository masterienRepository;
    private final ProjetRepository projetRepository;
    private final HabilitationRepository habilitationRepository;

    public record ActivityFile(byte[] bytes, String filename, String contentType) {}

    public ActivityFile generate(Chercheur me, int year, String formatStr) {
        String fmt = formatStr == null ? "pdf" : formatStr.trim().toLowerCase(Locale.ROOT);
        if (!"pdf".equals(fmt) && !"docx".equals(fmt)) {
            throw new ValidationException("Format invalide (attendu : pdf ou docx).");
        }

        List<Publication> pubs = publicationRepository.findByChercheurs_Id(me.getId()).stream()
                .filter(Publication::estPubliee)
                .filter(p -> year <= 0 || java.util.Objects.equals(yearOf(p), year))
                .toList();
        List<Doctorant> docs = doctorantRepository.findByDirecteurs_Id(me.getId());
        List<Masterien> masters = masterienRepository.findByEncadrants_Id(me.getId());
        String fullName = (me.getPrenom() + " " + me.getNom()).trim();
        List<Projet> projets = projetRepository.findByAnnee(year).stream()
                .filter(pr -> pr.getCoordinateur() != null
                        && pr.getCoordinateur().toLowerCase(Locale.ROOT).contains(me.getNom().toLowerCase(Locale.ROOT)))
                .toList();
        List<Habilitation> habs = habilitationRepository.findByTitulaireId(me.getId()).stream()
                .filter(h -> year <= 0 || java.util.Objects.equals(h.getAnnee(), year))
                .toList();

        try {
            byte[] bytes = "docx".equals(fmt)
                    ? buildDocx(me, fullName, year, pubs, docs, masters, projets, habs)
                    : buildPdf(me, fullName, year, pubs, docs, masters, projets, habs);
            String slug = me.getNom().replaceAll("[^a-zA-Z0-9_-]", "_");
            String filename = "LIMTIC_Activite_" + slug + "_" + year + "." + fmt;
            String contentType = "docx".equals(fmt)
                    ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    : "application/pdf";
            return new ActivityFile(bytes, filename, contentType);
        } catch (IOException e) {
            throw new IllegalStateException("Erreur lors de la génération de la fiche d'activité.", e);
        }
    }

    private static Integer yearOf(Publication p) {
        if (p.getAnnee() != null) return p.getAnnee();
        return p.getDatePublication() != null ? p.getDatePublication().getYear() : null;
    }

    private byte[] buildDocx(Chercheur me, String fullName, int year, List<Publication> pubs,
                             List<Doctorant> docs, List<Masterien> masters,
                             List<Projet> projets, List<Habilitation> habs) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addTitle(doc, "LIMTIC — Fiche d'activité individuelle (" + year + ")");
            addLine(doc, "Chercheur : " + fullName + (me.getGrade() != null ? " — " + me.getGrade() : ""));
            if (me.getEtablissement() != null) addLine(doc, "Établissement : " + me.getEtablissement().getNom());
            addLine(doc, "Document personnel (hors rapport officiel, sans numéro de CIN).");

            addSection(doc, "Publications validées (" + pubs.size() + ")");
            if (pubs.isEmpty()) addLine(doc, "Aucune publication validée sur la période.");
            for (Publication p : pubs) {
                addLine(doc, "• " + p.getTitre()
                        + (p.getVenue() != null ? " — " + p.getVenue() : "")
                        + (p.getClassement() != null ? " [" + p.getClassement() + "]" : ""));
            }

            addSection(doc, "Doctorants encadrés (" + docs.size() + ")");
            if (docs.isEmpty()) addLine(doc, "Aucun doctorant.");
            for (Doctorant d : docs) {
                addLine(doc, "• " + d.getPrenom() + " " + d.getNom() + " (" + d.getStatut() + ")"
                        + (d.getSujetThese() != null ? " — " + d.getSujetThese() : ""));
            }

            addSection(doc, "Étudiants en mastère encadrés (" + masters.size() + ")");
            if (masters.isEmpty()) addLine(doc, "Aucun étudiant en mastère.");
            for (Masterien m : masters) {
                addLine(doc, "• " + m.getPrenom() + " " + m.getNom() + " (" + m.getStatut() + ")"
                        + (m.getSujetMemoire() != null ? " — " + m.getSujetMemoire() : ""));
            }

            if (!projets.isEmpty()) {
                addSection(doc, "Projets coordonnés (" + projets.size() + ")");
                for (Projet pr : projets) addLine(doc, "• " + pr.getIntitule());
            }
            if (!habs.isEmpty()) {
                addSection(doc, "Habilitations (" + habs.size() + ")");
                for (Habilitation h : habs) addLine(doc, "• " + h.getTitre() + " (" + h.getAnnee() + ")");
            }

            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildPdf(Chercheur me, String fullName, int year, List<Publication> pubs,
                            List<Doctorant> docs, List<Masterien> masters,
                            List<Projet> projets, List<Habilitation> habs) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 42, 42);
            PdfWriter.getInstance(doc, out);
            doc.open();

            var titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, new Color(20, 60, 120));
            var secFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
            var bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            var mutedFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, Color.GRAY);

            doc.add(new Paragraph("LIMTIC — Fiche d'activité individuelle (" + year + ")", titleFont));
            doc.add(new Paragraph("Chercheur : " + fullName + (me.getGrade() != null ? " — " + me.getGrade() : ""), bodyFont));
            if (me.getEtablissement() != null) {
                doc.add(new Paragraph("Établissement : " + me.getEtablissement().getNom(), bodyFont));
            }
            doc.add(new Paragraph("Document personnel (hors rapport officiel, sans numéro de CIN).", mutedFont));

            doc.add(new Paragraph("\nPublications validées (" + pubs.size() + ")", secFont));
            if (pubs.isEmpty()) doc.add(new Paragraph("Aucune publication validée sur la période.", bodyFont));
            for (Publication p : pubs) {
                doc.add(new Paragraph("• " + p.getTitre()
                        + (p.getVenue() != null ? " — " + p.getVenue() : "")
                        + (p.getClassement() != null ? " [" + p.getClassement() + "]" : ""), bodyFont));
            }

            doc.add(new Paragraph("\nDoctorants encadrés (" + docs.size() + ")", secFont));
            if (docs.isEmpty()) doc.add(new Paragraph("Aucun doctorant.", bodyFont));
            for (Doctorant d : docs) {
                doc.add(new Paragraph("• " + d.getPrenom() + " " + d.getNom() + " (" + d.getStatut() + ")"
                        + (d.getSujetThese() != null ? " — " + d.getSujetThese() : ""), bodyFont));
            }

            doc.add(new Paragraph("\nÉtudiants en mastère encadrés (" + masters.size() + ")", secFont));
            if (masters.isEmpty()) doc.add(new Paragraph("Aucun étudiant en mastère.", bodyFont));
            for (Masterien m : masters) {
                doc.add(new Paragraph("• " + m.getPrenom() + " " + m.getNom() + " (" + m.getStatut() + ")"
                        + (m.getSujetMemoire() != null ? " — " + m.getSujetMemoire() : ""), bodyFont));
            }

            if (!projets.isEmpty()) {
                doc.add(new Paragraph("\nProjets coordonnés (" + projets.size() + ")", secFont));
                for (Projet pr : projets) doc.add(new Paragraph("• " + pr.getIntitule(), bodyFont));
            }
            if (!habs.isEmpty()) {
                doc.add(new Paragraph("\nHabilitations (" + habs.size() + ")", secFont));
                for (Habilitation h : habs) doc.add(new Paragraph("• " + h.getTitre() + " (" + h.getAnnee() + ")", bodyFont));
            }

            doc.close();
            return out.toByteArray();
        }
    }

    private static void addTitle(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        XWPFRun r = p.createRun();
        r.setBold(true);
        r.setFontSize(15);
        r.setText(text);
    }

    private static void addSection(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(200);
        XWPFRun r = p.createRun();
        r.setBold(true);
        r.setFontSize(12);
        r.setText(text);
    }

    private static void addLine(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.createRun().setText(text);
    }
}
