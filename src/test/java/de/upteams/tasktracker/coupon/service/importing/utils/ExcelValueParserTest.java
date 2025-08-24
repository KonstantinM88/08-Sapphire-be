package de.upteams.tasktracker.coupon.service.importing.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.util.Locale;

import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelValueParser.*;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ExcelValueParser")
class ExcelValueParserTest {

    XSSFWorkbook wb;
    Sheet sheet;
    DataFormatter fmt;
    FormulaEvaluator eval;

    @BeforeEach
    void setUp() {
        wb = new XSSFWorkbook();
        sheet = wb.createSheet("T");
        fmt = new DataFormatter(Locale.ROOT, true);
        eval = wb.getCreationHelper().createFormulaEvaluator();
    }

    @AfterEach
    void tearDown() throws Exception {
        wb.close();
    }

    @Nested
    @DisplayName("getString(...)")
    class GetStringTests {

        @Test
        @DisplayName("Returns null for negative index, missing cell, or BLANK")
        void returnsNullForInvalidOrBlank() {
            Row r = sheet.createRow(0);
            r.createCell(0, CellType.BLANK);
            assertThat(getString(r, -1, fmt, eval)).isNull();
            assertThat(getString(r, 1, fmt, eval)).isNull();
            assertThat(getString(r, 0, fmt, eval)).isNull();
        }

        @Test
        @DisplayName("Normalizes NBSP and multiple spaces")
        void normalizesWhitespace() {
            Row r = sheet.createRow(0);
            r.createCell(0, CellType.STRING).setCellValue("\u00A0 a  \u00A0 b  ");
            assertThat(getString(r, 0, fmt, eval)).isEqualTo("a b");
        }

        @Test
        @DisplayName("Preserves leading zeros via data format")
        void preservesLeadingZeros() {
            Row r = sheet.createRow(0);
            Cell c = r.createCell(0, CellType.NUMERIC);
            c.setCellValue(123d);
            CellStyle st = wb.createCellStyle();
            st.setDataFormat(wb.createDataFormat().getFormat("000000"));
            c.setCellStyle(st);
            assertThat(getString(r, 0, fmt, eval)).isEqualTo("000123");
        }

        @Test
        @DisplayName("Evaluates formulas to formatted string")
        void evaluatesFormula() {
            Row r = sheet.createRow(0);
            r.createCell(0, CellType.STRING).setCellValue("foo");
            Cell f = r.createCell(1, CellType.FORMULA);
            f.setCellFormula("A1&\"bar\"");
            eval.evaluateFormulaCell(f);
            assertThat(getString(r, 1, fmt, eval)).isEqualTo("foobar");
        }
    }

    @Nested
    @DisplayName("getDate(...)")
    class GetDateTests {

        @Test
        @DisplayName("Returns null for negative index, missing cell, BLANK, and blank text")
        void nullOnInvalidOrBlank() {
            Row r = sheet.createRow(0);
            r.createCell(0, CellType.BLANK);
            assertThat(getDate(r, -1, eval, fmt)).isNull();
            assertThat(getDate(r, 1, eval, fmt)).isNull();
            assertThat(getDate(r, 0, eval, fmt)).isNull();
            Row r2 = sheet.createRow(1);
            r2.createCell(0, CellType.STRING).setCellValue("   ");
            assertThat(getDate(r2, 0, eval, fmt)).isNull();
        }

        @Test
        @DisplayName("Parses numeric date with date format")
        void numericWithDateFormat() {
            Row r = sheet.createRow(0);
            Cell c = r.createCell(0, CellType.NUMERIC);
            c.setCellValue(java.sql.Date.valueOf(LocalDate.of(2025, 8, 10)));
            CellStyle style = wb.createCellStyle();
            style.setDataFormat(wb.createDataFormat().getFormat("mmm d, yyyy"));
            c.setCellStyle(style);
            assertThat(getDate(r, 0, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
        }

        @Test
        @DisplayName("Parses formula resulting in date")
        void formulaResultingInDate() {
            Row r = sheet.createRow(0);
            double serial = DateUtil.getExcelDate(java.sql.Date.valueOf(LocalDate.of(2025, 8, 10)));
            Cell base = r.createCell(0, CellType.NUMERIC);
            base.setCellValue(serial);
            CellStyle style = wb.createCellStyle();
            style.setDataFormat(wb.createDataFormat().getFormat("yyyy-mm-dd"));
            base.setCellStyle(style);
            Cell f = r.createCell(1, CellType.FORMULA);
            f.setCellFormula("A1");
            eval.evaluateFormulaCell(f);
            assertThat(getDate(r, 1, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
        }

        @Test
        @DisplayName("Parses English month with NBSP and double spaces")
        void englishMonthNbspAndDoubleSpaces() {
            Row r = sheet.createRow(0);
            r.createCell(0, CellType.STRING).setCellValue("\u00A0Aug  10,2025\u00A0");
            assertThat(getDate(r, 0, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
        }

        @Test
        @DisplayName("Parses ISO date and European date")
        void isoAndEuropean() {
            Row r1 = sheet.createRow(0);
            r1.createCell(0, CellType.STRING).setCellValue("2025-08-10");
            assertThat(getDate(r1, 0, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
            Row r2 = sheet.createRow(1);
            r2.createCell(0, CellType.STRING).setCellValue("10.08.2025");
            assertThat(getDate(r2, 0, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
        }

        @Test
        @DisplayName("Parses Excel serial date represented as text")
        void excelSerialAsText() {
            Row r = sheet.createRow(0);
            double serial = DateUtil.getExcelDate(java.sql.Date.valueOf(LocalDate.of(2025, 8, 10)));
            r.createCell(0, CellType.STRING).setCellValue(Double.toString(serial));
            assertThat(getDate(r, 0, eval, fmt)).isEqualTo(LocalDate.of(2025, 8, 10));
        }

        @Test
        @DisplayName("Formula producing empty string returns null")
        void formulaEmptyStringReturnsNull() {
            Row r = sheet.createRow(0);
            Cell f = r.createCell(0, CellType.FORMULA);
            f.setCellFormula("\"\"");
            eval.evaluateFormulaCell(f);
            assertThat(getDate(r, 0, eval, fmt)).isNull();
        }

        @Test
        @DisplayName("Error cell returns null")
        void errorCellReturnsNull() {
            Row r = sheet.createRow(0);
            Cell e = r.createCell(0, CellType.ERROR);
            e.setCellErrorValue(FormulaError.VALUE.getCode());
            assertThat(getDate(r, 0, eval, fmt)).isNull();
        }
    }

    @Nested
    @DisplayName("cellAddress(...)")
    class CellAddressTests {

        @Test
        @DisplayName("Returns A1 addresses for various coordinates")
        void returnsA1() {
            Row r1 = sheet.createRow(6);
            r1.createCell(0);
            assertThat(cellAddress(r1, 0)).isEqualTo("A7");
            Row r2 = sheet.createRow(79);
            r2.createCell(2);
            assertThat(cellAddress(r2, 2)).isEqualTo("C80");
            Row r3 = sheet.createRow(4);
            r3.createCell(26);
            assertThat(cellAddress(r3, 26)).isEqualTo("AA5");
        }

        @Test
        @DisplayName("Returns empty string for null row or negative column")
        void returnsEmptyOnInvalidArgs() {
            assertThat(cellAddress(null, 0)).isEqualTo("");
            Row r = sheet.createRow(0);
            assertThat(cellAddress(r, -1)).isEqualTo("");
        }
    }
}
