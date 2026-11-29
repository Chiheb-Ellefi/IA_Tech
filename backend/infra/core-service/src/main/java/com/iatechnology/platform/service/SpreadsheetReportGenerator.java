package com.iatechnology.platform.service;

import com.iatechnology.platform.dto.ReportPreviewDTO;
import com.iatechnology.platform.dto.ReportPreviewDTO.SectionPreview;
import com.iatechnology.platform.dto.ReportPreviewDTO.TableauDetaille;
import com.iatechnology.platform.dto.ReportSummaryDTO;
import com.iatechnology.platform.dto.ReportSummaryDTO.LigneRecap;
import com.iatechnology.platform.dto.ReportSummaryDTO.RubriqueRecap;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Générateur Excel (.xlsx), CSV par tableau et archive ZIP.
 */
@Component
public class SpreadsheetReportGenerator {

    public byte[] generateXlsx(ReportPreviewDTO preview) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = wb.createCellStyle();
            Font hf = wb.createFont();
            hf.setBold(true);
            headerStyle.setFont(hf);

            for (SectionPreview sec : preview.getSections()) {
                switch (sec.getType()) {
                    case "IDENTITE" -> writeKvSheet(wb, "Identite_F1", sec.getContenu(), headerStyle);
                    case "RESUME" -> writeKvSheet(wb, "Resume_F2", sec.getContenu(), headerStyle);
                    case "RECAPITULATIF" -> writeRecapSheet(wb, sec.getContenu(), headerStyle);
                    case "TABLEAUX_DETAILLES" -> {
                        for (TableauDetaille t : sec.getTableaux()) {
                            writeTableSheet(wb, t, preview.isWithCin(), headerStyle);
                        }
                    }
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateTableCsv(TableauDetaille t, boolean withCin) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        List<String> cols = t.getColonnes();
        sb.append(joinCsv(cols)).append("\r\n");
        for (Map<String, Object> row : t.getLignes()) {
            List<String> vals = cols.stream()
                    .map(col -> (!withCin && isCinColumn(col)) ? "" : str(row.get(col)))
                    .toList();
            sb.append(joinCsv(vals)).append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] generateZip(ReportPreviewDTO preview, byte[] primaryDocBytes, String primaryEntryName) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(); ZipOutputStream zos = new ZipOutputStream(baos)) {
            if (primaryDocBytes != null && primaryEntryName != null) {
                zos.putNextEntry(new ZipEntry(primaryEntryName));
                zos.write(primaryDocBytes);
                zos.closeEntry();
            }
            zos.putNextEntry(new ZipEntry("LIMTIC_Rapport_" + preview.getAnnee() + ".xlsx"));
            zos.write(generateXlsx(preview));
            zos.closeEntry();

            for (SectionPreview sec : preview.getSections()) {
                if (!"TABLEAUX_DETAILLES".equals(sec.getType())) continue;
                for (TableauDetaille t : sec.getTableaux()) {
                    String csvName = "tables/" + (t.getCode() != null ? t.getCode() : t.getNumero()) + ".csv";
                    zos.putNextEntry(new ZipEntry(csvName));
                    zos.write(generateTableCsv(t, preview.isWithCin()));
                    zos.closeEntry();
                }
            }
            zos.finish();
            return baos.toByteArray();
        }
    }

    @SuppressWarnings("unchecked")
    private void writeKvSheet(Workbook wb, String name, Object contenu, CellStyle headerStyle) {
        Sheet s = wb.createSheet(safeSheetName(name));
        Row h = s.createRow(0);
        createCell(h, 0, "Champ", headerStyle);
        createCell(h, 1, "Valeur", headerStyle);
        if (contenu instanceof Map<?, ?> map) {
            int r = 1;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                Row row = s.createRow(r++);
                row.createCell(0).setCellValue(str(e.getKey()));
                row.createCell(1).setCellValue(str(e.getValue()));
            }
        }
    }

    private void writeRecapSheet(Workbook wb, Object contenu, CellStyle headerStyle) {
        Sheet s = wb.createSheet("Recapitulatif");
        Row h = s.createRow(0);
        createCell(h, 0, "Rubrique", headerStyle);
        createCell(h, 1, "Nombre", headerStyle);
        if (!(contenu instanceof ReportSummaryDTO summary)) return;
        int r = 1;
        for (RubriqueRecap rub : summary.getRubriques()) {
            Row sr = s.createRow(r++);
            createCell(sr, 0, rub.getNumero() + ". " + rub.getTitre(), headerStyle);
            for (LigneRecap l : rub.getLignes()) {
                Row row = s.createRow(r++);
                row.createCell(0).setCellValue(l.getLibelle());
                row.createCell(1).setCellValue(l.getValeur());
            }
        }
    }

    private void writeTableSheet(Workbook wb, TableauDetaille t, boolean withCin, CellStyle headerStyle) {
        String base = (t.getNumero() != null ? t.getNumero() + "_" : "") + (t.getCode() != null ? t.getCode() : t.getTitre());
        Sheet s = wb.createSheet(safeSheetName(base));
        List<String> cols = t.getColonnes();
        Row h = s.createRow(0);
        for (int c = 0; c < cols.size(); c++) {
            createCell(h, c, cols.get(c), headerStyle);
        }
        int r = 1;
        for (Map<String, Object> rowMap : t.getLignes()) {
            Row row = s.createRow(r++);
            for (int c = 0; c < cols.size(); c++) {
                String col = cols.get(c);
                Object val = (!withCin && isCinColumn(col)) ? "" : rowMap.get(col);
                row.createCell(c).setCellValue(str(val));
            }
        }
        Row tot = s.createRow(r + 1);
        createCell(tot, 0, t.getTotalPhrase(), headerStyle);
    }

    private static void createCell(Row row, int idx, String val, CellStyle style) {
        Cell c = row.createCell(idx);
        c.setCellValue(val != null ? val : "");
        if (style != null) c.setCellStyle(style);
    }

    private static String safeSheetName(String raw) {
        String clean = raw.replaceAll("[\\\\/?*\\[\\]:]", "_");
        return clean.length() > 31 ? clean.substring(0, 31) : clean;
    }

    private static String joinCsv(List<String> values) {
        return values.stream().map(SpreadsheetReportGenerator::escapeCsv).reduce((a, b) -> a + ";" + b).orElse("");
    }

    private static String escapeCsv(String val) {
        if (val == null) return "";
        if (val.contains(";") || val.contains("\"") || val.contains("\n") || val.contains("\r")) {
            return "\"" + val.replace("\"", "\"\"") + "\"";
        }
        return val;
    }

    private static boolean isCinColumn(String colName) {
        return colName != null && colName.toUpperCase().contains("CIN");
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
