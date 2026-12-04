package com.iatechnology.platform.util;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExcelUtilTest {

    @Test
    void convertsFirstSheetToCsvStreamForImport() throws Exception {
        byte[] xlsx;
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Publications");
            Row h = sheet.createRow(0);
            h.createCell(0).setCellValue("titre");
            h.createCell(1).setCellValue("annee");
            h.createCell(2).setCellValue("auteurs");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Titre; avec point-virgule");
            r1.createCell(1).setCellValue(2025);
            r1.createCell(2).setCellValue("Amira Ben Salah, Karim Trabelsi");

            wb.write(out);
            xlsx = out.toByteArray();
        }

        try (InputStream csv = ExcelUtil.toCsvStream(new ByteArrayInputStream(xlsx))) {
            List<Map<String, String>> parsed = CsvUtil.parse(csv);
            assertEquals(1, parsed.size());
            assertEquals("Titre; avec point-virgule", parsed.get(0).get("titre"));
            assertEquals("2025", parsed.get(0).get("annee"));
            assertEquals("Amira Ben Salah, Karim Trabelsi", parsed.get(0).get("auteurs"));
        }
    }
}
