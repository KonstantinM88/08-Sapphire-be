package de.upteams.tasktracker.coupon.service.importing.utils;

import org.apache.poi.ss.usermodel.*;

import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelRowReader.bad;
import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelRowReader.normalize;

public class ExcelValidation {

    public static Sheet requireSheet(Workbook wb) {
        if (wb.getNumberOfSheets() == 0) {
            throw bad("Excel file has no sheets");
        }
        return wb.getSheetAt(0);
    }

    public static boolean isBusinessEmpty(String code, String state, String issued, String expires) {
        return isBlank(code) && isBlank(state) && isBlank(issued) && isBlank(expires);
    }

    public static void validateHeader(Row header, DataFormatter fmt) {
        for (HeaderColumn col : HeaderColumn.values()) {
            final Cell cell = header.getCell(col.getPosition(), Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            final String actual = (cell == null) ? "" : normalize(fmt.formatCellValue(cell));
            final String expected = col.getHeaderLabel();
            if (!expected.equalsIgnoreCase(actual)) {
                throw bad("Invalid header at column " + (col.getPosition() + 1)
                        + ": expected '" + expected + "', got '" + actual + "'");
            }
        }
    }

    public static boolean isBlank(String rowString) {
        return rowString == null || rowString.isBlank();
    }

}
