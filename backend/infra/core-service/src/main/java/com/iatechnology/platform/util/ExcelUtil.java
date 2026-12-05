package com.iatechnology.platform.util;

import com.iatechnology.platform.exception.ValidationException;
import org.apache.poi.ss.usermodel.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Conversion de la première feuille d'un classeur Excel (.xlsx / .xls) vers un flux CSV UTF-8 (';'),
 * afin de réutiliser exactement les règles d'import de {@link com.iatechnology.platform.service.ImportService} (RA-15).
 */
public final class ExcelUtil {

    private ExcelUtil() {}

    public static InputStream toCsvStream(InputStream in) throws IOException {
        try (Workbook wb = WorkbookFactory.create(in)) {
            if (wb.getNumberOfSheets() == 0) {
                return new ByteArrayInputStream(new byte[0]);
            }
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
            StringBuilder csv = new StringBuilder();

            int maxCols = 0;
            for (Row row : sheet) {
                if (row.getLastCellNum() > maxCols) maxCols = row.getLastCellNum();
            }

            for (Row row : sheet) {
                boolean hasValue = false;
                StringBuilder line = new StringBuilder();
                for (int c = 0; c < maxCols; c++) {
                    if (c > 0) line.append(';');
                    Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    String val = cell == null ? "" : formatCell(cell, formatter, evaluator);
                    if (!val.isBlank()) hasValue = true;
                    line.append(escapeCsv(val));
                }
                if (hasValue) {
                    csv.append(line).append('\n');
                }
            }
            return new ByteArrayInputStream(csv.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new ValidationException("Fichier Excel illisible ou corrompu.");
        }
    }

    private static String formatCell(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        return formatter.formatCellValue(cell, evaluator).trim();
    }

    private static String escapeCsv(String v) {
        if (v.indexOf(';') >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }
}
