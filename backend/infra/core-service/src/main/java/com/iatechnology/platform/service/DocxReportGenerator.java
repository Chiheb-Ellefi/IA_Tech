package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportChecksDTO;
import com.iatechnology.platform.dto.ReportChecksDTO.CheckItem;
import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO.SectionPreview;
import com.iatechnology.platform.dto.ReportPreviewDTO.TableauDetaille;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.dto.ReportSummaryDTO.LigneRecap;
import com.iatechnology.platform.dto.ReportSummaryDTO.RubriqueRecap;
import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTShd;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STShd;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Générateur Word (.docx) via Apache POI XWPF.
 * - Page de garde (sans surlignage jaune)
 * - Filigrane/bandeau « PROVISOIRE – NON VALIDÉ » en en-tête si provisoire
 * - En-têtes de tableaux répétés sur chaque page (w:tblHeader)
 * - Surlignage jaune (FFFF00) uniquement sur les cellules de données (pas sur en-têtes, titres, page de garde ni budget)
 * - Aucune troncature de texte ; CIN écrit uniquement si withCin=true
 * - Annexe des points à corriger en version provisoire
 */
@Component
public class DocxReportGenerator {

    private static final String YELLOW_HEX = "FFFF00";
    private static final String HEADER_BG_HEX = "D9E2F3";

    public byte[] generate(ReportPreviewDTO preview, ReportChecksDTO checks, boolean provisoire) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (provisoire) {
                XWPFHeader header = doc.createHeader(HeaderFooterType.DEFAULT);
                XWPFParagraph hp = header.createParagraph();
                hp.setAlignment(ParagraphAlignment.CENTER);
                XWPFRun hr = hp.createRun();
                hr.setText("PROVISOIRE – NON VALIDÉ");
                hr.setBold(true);
                hr.setColor("CC0000");
                hr.setFontSize(11);
            }

            // 1. Page de garde + en-tête fixe
            writeCoverPage(doc, preview, provisoire);

            // 2. Sections dans l'ordre du gabarit
            for (SectionPreview sec : preview.getSections()) {
                switch (sec.getType()) {
                    case "IDENTITE" -> writeIdentiteSection(doc, sec);
                    case "RESUME" -> writeResumeSection(doc, sec);
                    case "RECAPITULATIF" -> writeRecapSection(doc, sec);
                    case "TABLEAUX_DETAILLES" -> writeTableauxSection(doc, sec, preview.isWithCin());
                }
            }

            // 3. Annexe des points à corriger (version provisoire)
            if (provisoire && checks != null) {
                writeAnnexeChecks(doc, checks);
            }

            doc.write(out);
            return out.toByteArray();
        }
    }

    private void writeCoverPage(XWPFDocument doc, ReportPreviewDTO preview, boolean provisoire) {
        for (String line : preview.getEnTeteFixe()) {
            XWPFParagraph p = doc.createParagraph();
            p.setAlignment(ParagraphAlignment.CENTER);
            p.setSpacingAfter(40);
            XWPFRun r = p.createRun();
            r.setText(line);
            r.setBold(true);
            r.setFontSize(12);
        }

        XWPFParagraph spacer = doc.createParagraph();
        spacer.setSpacingBefore(400);

        XWPFParagraph title = doc.createParagraph();
        title.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun tr = title.createRun();
        tr.setText("RAPPORT D'ACTIVITÉ ANNUEL — " + preview.getAnnee());
        tr.setBold(true);
        tr.setFontSize(20);

        if (provisoire) {
            XWPFParagraph wp = doc.createParagraph();
            wp.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun wr = wp.createRun();
            wr.setText("VERSION PROVISOIRE – NON VALIDÉE");
            wr.setBold(true);
            wr.setColor("CC0000");
            wr.setFontSize(13);
        }

        XWPFParagraph brk = doc.createParagraph();
        brk.setPageBreak(true);
    }

    @SuppressWarnings("unchecked")
    private void writeIdentiteSection(XWPFDocument doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), 14);
        Map<String, Object> m = (Map<String, Object>) sec.getContenu();
        if (m == null) return;
        XWPFTable table = doc.createTable(1, 2);
        setHeaderRow(table.getRow(0), List.of("Champ", "Valeur"));
        addIdentiteRow(table, "Université", m.get("universite"));
        addIdentiteRow(table, "Établissement", m.get("etablissement"));
        addIdentiteRow(table, "Dénomination LR/UR", m.get("denominationLR"));
        addIdentiteRow(table, "Code structure", m.get("codeStructure"));
        addIdentiteRow(table, "Chef LR/UR", m.get("chefLR"));
        addIdentiteRow(table, "Grade", m.get("grade"));
        addIdentiteRow(table, "Fonction administrative", m.get("fonctionAdministrative"));
        addIdentiteRow(table, "Tél", m.get("tel"));
        addIdentiteRow(table, "Fax", m.get("fax"));
        addIdentiteRow(table, "E-mail", m.get("email"));
        addIdentiteRow(table, "Site Web", m.get("siteWeb"));
        doc.createParagraph();
    }

    private void addIdentiteRow(XWPFTable table, String label, Object val) {
        XWPFTableRow row = table.createRow();
        setCellText(row.getCell(0), label, true, null);
        setCellText(row.getCell(1), str(val), false, null);
    }

    @SuppressWarnings("unchecked")
    private void writeResumeSection(XWPFDocument doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), 14);
        Map<String, Object> m = (Map<String, Object>) sec.getContenu();
        if (m == null) return;
        addLabeledBlock(doc, "Historique :", str(m.get("historique")));
        addLabeledBlock(doc, "Thématiques essentielles :", str(m.get("thematiques")));
        addLabeledBlock(doc, "Bilan global :", str(m.get("bilanGlobal")));
    }

    private void addLabeledBlock(XWPFDocument doc, String label, String value) {
        XWPFParagraph p = doc.createParagraph();
        XWPFRun r1 = p.createRun();
        r1.setText(label + " ");
        r1.setBold(true);
        XWPFRun r2 = p.createRun();
        r2.setText(value);
    }

    private void writeRecapSection(XWPFDocument doc, SectionPreview sec) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), 14);
        if (!(sec.getContenu() instanceof ReportSummaryDTO summary)) return;

        XWPFTable table = doc.createTable(1, 2);
        setHeaderRow(table.getRow(0), List.of("Rubrique", "Nombre"));

        for (RubriqueRecap rub : summary.getRubriques()) {
            XWPFTableRow secRow = table.createRow();
            setCellText(secRow.getCell(0), rub.getNumero() + ". " + rub.getTitre(), true, HEADER_BG_HEX);
            setCellText(secRow.getCell(1), "", true, HEADER_BG_HEX);
            for (LigneRecap ligne : rub.getLignes()) {
                XWPFTableRow lr = table.createRow();
                setCellText(lr.getCell(0), ligne.getLibelle(), false, null);
                // Surlignage jaune uniquement sur la colonne Nombre du récapitulatif
                setCellText(lr.getCell(1), ligne.getValeur(), false, YELLOW_HEX);
            }
        }
        doc.createParagraph();
    }

    private void writeTableauxSection(XWPFDocument doc, SectionPreview sec, boolean withCin) {
        addHeading(doc, sec.getNumero() + ". " + sec.getTitre(), 14);
        for (TableauDetaille t : sec.getTableaux()) {
            addHeading(doc, t.getNumero() + " " + t.getTitre(), 12);
            List<String> cols = t.getColonnes();
            if (cols.isEmpty()) continue;

            XWPFTable table = doc.createTable(1, cols.size());
            setHeaderRow(table.getRow(0), cols);

            String dataShade = t.isSurligneJaune() ? YELLOW_HEX : null;
            for (Map<String, Object> rowMap : t.getLignes()) {
                XWPFTableRow row = table.createRow();
                for (int c = 0; c < cols.size(); c++) {
                    String colName = cols.get(c);
                    Object val = rowMap.get(colName);
                    if (!withCin && isCinColumn(colName)) {
                        val = "";
                    }
                    setCellText(row.getCell(c), str(val), false, dataShade);
                }
            }

            XWPFParagraph tot = doc.createParagraph();
            tot.setSpacingBefore(60);
            tot.setSpacingAfter(140);
            XWPFRun tr = tot.createRun();
            tr.setText(t.getTotalPhrase());
            tr.setItalic(true);
            tr.setBold(true);
        }
    }

    private void writeAnnexeChecks(XWPFDocument doc, ReportChecksDTO checks) {
        XWPFParagraph brk = doc.createParagraph();
        brk.setPageBreak(true);
        addHeading(doc, "ANNEXE — Points à corriger (version provisoire)", 14);

        if (checks.getBloquants().isEmpty() && checks.getAvertissements().isEmpty()) {
            XWPFParagraph ok = doc.createParagraph();
            ok.createRun().setText("Aucun point à corriger détecté.");
            return;
        }

        if (!checks.getBloquants().isEmpty()) {
            addHeading(doc, "Contrôles bloquants (" + checks.getBloquantCount() + ")", 12);
            for (CheckItem item : checks.getBloquants()) {
                XWPFParagraph p = doc.createParagraph();
                XWPFRun r = p.createRun();
                r.setText("[BLOQUANT - " + item.getCode() + "] " + item.getMessage());
                r.setColor("CC0000");
            }
        }
        if (!checks.getAvertissements().isEmpty()) {
            addHeading(doc, "Avertissements (" + checks.getAvertissementCount() + ")", 12);
            for (CheckItem item : checks.getAvertissements()) {
                XWPFParagraph p = doc.createParagraph();
                p.createRun().setText("[AVERTISSEMENT - " + item.getCode() + "] " + item.getMessage());
            }
        }
    }

    private static void addHeading(XWPFDocument doc, String text, int fontSize) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(160);
        p.setSpacingAfter(80);
        p.setKeepNext(true);
        XWPFRun r = p.createRun();
        r.setText(text);
        r.setBold(true);
        r.setFontSize(fontSize);
    }

    private static void setHeaderRow(XWPFTableRow row, List<String> headers) {
        CTRow ctRow = row.getCtRow();
        if (ctRow.getTrPr() == null) ctRow.addNewTrPr();
        ctRow.getTrPr().addNewTblHeader(); // Répète l'en-tête sur chaque page
        for (int i = 0; i < headers.size(); i++) {
            XWPFTableCell cell = row.getCell(i);
            if (cell == null) cell = row.addNewTableCell();
            setCellText(cell, headers.get(i), true, HEADER_BG_HEX);
        }
    }

    private static void setCellText(XWPFTableCell cell, String text, boolean bold, String bgHex) {
        if (cell.getParagraphs().isEmpty()) cell.addParagraph();
        XWPFParagraph p = cell.getParagraphs().get(0);
        p.setSpacingBefore(20);
        p.setSpacingAfter(20);
        XWPFRun r = p.createRun();
        r.setText(text != null ? text : "");
        r.setBold(bold);
        r.setFontSize(9);

        if (bgHex != null) {
            CTTcPr tcPr = cell.getCTTc().isSetTcPr() ? cell.getCTTc().getTcPr() : cell.getCTTc().addNewTcPr();
            CTShd shd = tcPr.isSetShd() ? tcPr.getShd() : tcPr.addNewShd();
            shd.setVal(STShd.CLEAR);
            shd.setColor("auto");
            shd.setFill(bgHex);
        }
    }

    private static boolean isCinColumn(String colName) {
        return colName != null && colName.toUpperCase().contains("CIN");
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
