package de.upteams.tasktracker.coupon.service.importing.utils;

import de.upteams.tasktracker.coupon.exception.CouponImportException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ExcelValidationTest {

    @Test
    @DisplayName("validateHeader passes for exact labels and positions")
    void validateHeaderOk() {
        var wb = new XSSFWorkbook();
        XSSFSheet s = wb.createSheet();
        XSSFRow h = s.createRow(0);
        h.createCell(0).setCellValue("Code");
        h.createCell(1).setCellValue("State");
        h.createCell(2).setCellValue("Issued");
        h.createCell(3).setCellValue("Expires");

        assertThatCode(() -> ExcelValidation.validateHeader(h, new DataFormatter()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validateHeader fails when label is incorrect")
    void validateHeaderWrongLabel() {
        var wb = new XSSFWorkbook();
        XSSFSheet s = wb.createSheet();
        XSSFRow h = s.createRow(0);
        h.createCell(0).setCellValue("Code");
        h.createCell(1).setCellValue("Status");
        h.createCell(2).setCellValue("Issued");
        h.createCell(3).setCellValue("Expires");

        assertThatThrownBy(() -> ExcelValidation.validateHeader(h, new DataFormatter()))
                .isInstanceOf(CouponImportException.class)
                .hasMessageContaining("Invalid header at column 2")
                .hasMessageContaining("expected 'State'")
                .hasMessageContaining("got 'Status'");
    }

    @Test
    @DisplayName("isRowVisuallyBlank returns true for spaces, NBSP, and empty formula")
    void visuallyBlankCases() {
        var wb = new XSSFWorkbook();
        var sheet = wb.createSheet();
        var fmt = new DataFormatter();
        var eval = wb.getCreationHelper().createFormulaEvaluator();

        Row r1 = sheet.createRow(0);
        r1.createCell(0, CellType.STRING).setCellValue("   ");
        assertThat(ExcelRowReader.isRowVisuallyBlank(r1, fmt, eval)).isTrue();

        Row r2 = sheet.createRow(1);
        r2.createCell(0, CellType.STRING).setCellValue("\u00A0");
        assertThat(ExcelRowReader.isRowVisuallyBlank(r2, fmt, eval)).isTrue();

        Row r3 = sheet.createRow(2);
        Cell f = r3.createCell(0, CellType.FORMULA);
        f.setCellFormula("\"\"");
        eval.evaluateFormulaCell(f);
        assertThat(ExcelRowReader.isRowVisuallyBlank(r3, fmt, eval)).isTrue();
    }

}
