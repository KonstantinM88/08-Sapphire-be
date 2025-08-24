package de.upteams.tasktracker.coupon.service.importing.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelRowReaderTest {

    XSSFWorkbook wb;
    Sheet sheet;
    DataFormatter fmt;
    FormulaEvaluator eval;

    @BeforeEach
    void setUp() {
        wb = new XSSFWorkbook();
        sheet = wb.createSheet("T");
        fmt = new DataFormatter();
        eval = wb.getCreationHelper().createFormulaEvaluator();
    }

    @AfterEach
    void tearDown() throws Exception {
        wb.close();
    }

    @Test
    void visually_blank_for_spaces_nbsp_and_empty_formula() {
        Row r1 = sheet.createRow(0);
        r1.createCell(0, CellType.STRING).setCellValue("   ");
        assertThat(ExcelRowReader.isRowVisuallyBlank(r1, fmt, eval)).isTrue();

        Row r2 = sheet.createRow(1);
        r2.createCell(0, CellType.STRING).setCellValue("\u00A0");
        assertThat(ExcelRowReader.isRowVisuallyBlank(r2, fmt, eval)).isTrue();

        Row r3 = sheet.createRow(2);
        Cell f = r3.createCell(0, CellType.FORMULA);
        f.setCellFormula("\"\""); // пустая строка
        eval.evaluateFormulaCell(f);
        assertThat(ExcelRowReader.isRowVisuallyBlank(r3, fmt, eval)).isTrue();
    }

    @Test
    void not_blank_when_any_visible_value_present() {
        Row r = sheet.createRow(0);
        r.createCell(0, CellType.STRING).setCellValue("x");
        assertThat(ExcelRowReader.isRowVisuallyBlank(r, fmt, eval)).isFalse();
    }
}
