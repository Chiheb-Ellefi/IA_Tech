package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportChecksDTO;
import com.iatechnology.platform.dto.ReportChecksDTO.CheckItem;
import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO.SectionPreview;
import com.iatechnology.platform.dto.ReportPreviewDTO.TableauDetaille;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.dto.ReportSummaryDTO.LigneRecap;
import com.iatechnology.platform.dto.ReportSummaryDTO.RubriqueRecap;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

/**
 * Générateur PDF via OpenPDF (aucune dépendance LibreOffice).
 * - Filigrane diagonal « PROVISOIRE – NON VALIDÉ » sur chaque page si provisoire
 * - En-têtes de tableaux répétés d'une page à l'autre (setHeaderRows(1))
 * - Aucune troncature, CIN masqué sauf withCin=true, annexe erreurs en provisoire
 */
@Component
public class PdfReportGenerator {

    private static final Font F_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
    private static final Font F_H1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(24, 54, 97));
    private static final Font F_H2 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(34, 72, 128));
    private static final Font F_TH = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.BLACK);
    private static final Font F_TD = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);
    private static final Font F_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.BLACK);
    private static final Font F_TOTAL = FontFactory.getFont(FontFactory.HELVETICA_BOLDOBLIQUE, 9, Color.DARK_GRAY);
    private static final Font F_ERR = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(180, 0, 0));

    private static final Color HEADER_BG = new Color(217, 226, 243);
    private static final Color YELLOW_BG = new Color(255, 255, 170);

    public byte[] generate(ReportPreviewDTO preview, ReportChecksDTO checks, boolean provisoire) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 32, 32, 42, 36);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        if (provisoire) {
            writer.setPageEvent(new WatermarkEvent("PROVISOIRE – NON VALIDÉ"));
        }

        doc.open();
        writeCover(doc, preview, provisoire);
        doc.newPage();

        for (SectionPreview sec : preview.getSections()) {
            switch (sec.getType()) {
                case "IDENTITE" -> writeIdentite(doc, sec);
                case "RESUME" -> writeResume(doc, sec);
                case "RECAPITULATIF" -> writeRecap(doc, sec);
                case "TABLEAUX_DETAILLES" -> writeTableaux(doc, sec, preview.isWithCin());
            }
        }

        if (provisoire && checks != null) {
            doc.newPage();
            writeAnnexe(doc, checks);
        }

        doc.close();
        return out.toByteArray();
    }

    private void writeCover(Document doc, ReportPreviewDTO preview, boolean provisoire) {
        for (String line : preview.getEnTeteFixe()) {
            Paragraph p = new Paragraph(line, F_BOLD);
            p.setAlignment(Element.ALIGN_CENTER);
            p.setSpacingAfter(4);
            doc.add(p);
        }
        Paragraph title = new Paragraph("\n\n\nRAPPORT D'ACTIVITÉ ANNUEL — " + preview.getAnnee(), F_TITLE);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(12);
        doc.add(title);

        if (provisoire) {
            Paragraph w = new Paragraph("VERSION PROVISOIRE – NON VALIDÉE", F_ERR);
            w.setAlignment(Element.ALIGN_CENTER);
            doc.add(w);
        }
    }

    @SuppressWarnings("unchecked")
    private void writeIdentite(Document doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), F_H1);
        Map<String, Object> m = (Map<String, Object>) sec.getContenu();
        if (m == null) return;
        PdfPTable table = new PdfPTable(new float[]{35f, 65f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        addHeaderCells(table, List.of("Champ", "Valeur"));
        addKv(table, "Université", m.get("universite"));
        addKv(table, "Établissement", m.get("etablissement"));
        addKv(table, "Dénomination LR/UR", m.get("denominationLR"));
        addKv(table, "Code structure", m.get("codeStructure"));
        addKv(table, "Chef LR/UR", m.get("chefLR"));
        addKv(table, "Grade", m.get("grade"));
        addKv(table, "Fonction administrative", m.get("fonctionAdministrative"));
        addKv(table, "Tél", m.get("tel"));
        addKv(table, "Fax", m.get("fax"));
        addKv(table, "E-mail", m.get("email"));
        addKv(table, "Site Web", m.get("siteWeb"));
        table.setSpacingAfter(10);
        doc.add(table);
    }

    private void addKv(PdfPTable table, String k, Object v) {
        table.addCell(cell(k, F_TH, null));
        table.addCell(cell(str(v), F_TD, null));
    }

    @SuppressWarnings("unchecked")
    private void writeResume(Document doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), F_H1);
        Map<String, Object> m = (Map<String, Object>) sec.getContenu();
        if (m == null) return;
        addLabeled(doc, "Historique : ", str(m.get("historique")));
        addLabeled(doc, "Thématiques essentielles : ", str(m.get("thematiques")));
        addLabeled(doc, "Bilan global : ", str(m.get("bilanGlobal")));
    }

    private void addLabeled(Document doc, String label, String val) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, F_BOLD));
        p.add(new Chunk(val, F_TD));
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private void writeRecap(Document doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), F_H1);
        if (!(sec.getContenu() instanceof ReportSummaryDTO summary)) return;
        PdfPTable table = new PdfPTable(new float[]{78f, 22f});
        table.setWidthPercentage(100);
        table.setHeaderRows(1);
        addHeaderCells(table, List.of("Rubrique", "Nombre"));

        for (RubriqueRecap rub : summary.getRubriques()) {
            table.addCell(cell(rub.getNumero() + ". " + rub.getTitre(), F_TH, HEADER_BG));
            table.addCell(cell("", F_TH, HEADER_BG));
            for (LigneRecap l : rub.getLignes()) {
                table.addCell(cell(l.getLibelle(), F_TD, null));
                table.addCell(cell(l.getValeur(), F_TD, YELLOW_BG));
            }
        }
        table.setSpacingAfter(12);
        doc.add(table);
    }

    private void writeTableaux(Document doc, SectionPreview sec, boolean withCin) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), F_H1);
        for (TableauDetaille t : sec.getTableaux()) {
            addHeading(doc, t.getNumero() + " " + t.getTitre(), F_H2);
            List<String> cols = t.getColonnes();
            if (cols.isEmpty()) continue;

            PdfPTable table = new PdfPTable(cols.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            addHeaderCells(table, cols);

            Color bg = t.isSurligneJaune() ? YELLOW_BG : null;
            for (Map<String, Object> row : t.getLignes()) {
                for (String col : cols) {
                    Object val = (!withCin && isCinColumn(col)) ? "" : row.get(col);
                    table.addCell(cell(str(val), F_TD, bg));
                }
            }
            table.setSpacingAfter(4);
            doc.add(table);

            Paragraph tot = new Paragraph(t.getTotalPhrase(), F_TOTAL);
            tot.setSpacingAfter(10);
            doc.add(tot);
        }
    }

    private void writeAnnexe(Document doc, ReportChecksDTO checks) {
        addHeading(doc, "ANNEXE — Points à corriger (version provisoire)", F_H1);
        if (checks.getBloquants().isEmpty() && checks.getAvertissements().isEmpty()) {
            doc.add(new Paragraph("Aucun point à corriger détecté.", F_TD));
            return;
        }
        if (!checks.getBloquants().isEmpty()) {
            addHeading(doc, "Contrôles bloquants (" + checks.getBloquantCount() + ")", F_H2);
            for (CheckItem item : checks.getBloquants()) {
                doc.add(new Paragraph("[BLOQUANT - " + item.getCode() + "] " + item.getMessage(), F_ERR));
            }
        }
        if (!checks.getAvertissements().isEmpty()) {
            addHeading(doc, "Avertissements (" + checks.getAvertissementCount() + ")", F_H2);
            for (CheckItem item : checks.getAvertissements()) {
                doc.add(new Paragraph("[AVERTISSEMENT - " + item.getCode() + "] " + item.getMessage(), F_TD));
            }
        }
    }

    private static void addHeading(Document doc, String text, Font f) {
        Paragraph p = new Paragraph(text, f);
        p.setSpacingBefore(8);
        p.setSpacingAfter(4);
        p.setKeepTogether(true);
        doc.add(p);
    }

    private static void addHeaderCells(PdfPTable table, List<String> cols) {
        for (String col : cols) {
            table.addCell(cell(col, F_TH, HEADER_BG));
        }
    }

    private static PdfPCell cell(String text, Font f, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text != null ? text : "", f));
        c.setPadding(4);
        if (bg != null) c.setBackgroundColor(bg);
        return c;
    }

    private static boolean isCinColumn(String colName) {
        return colName != null && colName.toUpperCase().contains("CIN");
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static class WatermarkEvent extends PdfPageEventHelper {
        private final String text;
        private static final Font WATERMARK_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 38, new Color(220, 200, 200));

        WatermarkEvent(String text) {
            this.text = text;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContentUnder();
            Phrase phrase = new Phrase(text, WATERMARK_FONT);
            ColumnText.showTextAligned(canvas, Element.ALIGN_CENTER, phrase, 297.5f, 421f, 45f);
        }
    }
}
