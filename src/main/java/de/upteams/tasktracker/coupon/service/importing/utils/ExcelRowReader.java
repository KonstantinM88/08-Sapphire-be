package de.upteams.tasktracker.coupon.service.importing.utils;

import de.upteams.tasktracker.coupon.dto.report.ImportErrorCode;
import de.upteams.tasktracker.coupon.dto.report.RowError;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import de.upteams.tasktracker.coupon.exception.CouponImportException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.http.HttpStatus;

import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelValueParser.*;

public class ExcelRowReader {

    public static boolean isRowVisuallyBlank(Row row, DataFormatter fmt, FormulaEvaluator eval) {
        if (row == null) return true;
        for (Cell c : row) {
            String v = fmt.formatCellValue(c, eval);
            if (v != null && !v.replace(NON_BREAKING_SPACE, ' ').trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static CouponStatus parseStatus(String stateValue) {
        return CouponStatus.getStatus(stateValue).orElse(null);
    }

    static String normalize(String rawString) {
        if (rawString == null) return "";
        rawString = rawString.replace(NON_BREAKING_SPACE, ' ').trim();
        return WHITESPACE_PATTERN.matcher(rawString).replaceAll(" ");
    }

    public static RowError err(Row row, int col, ImportErrorCode code, Object... args) {
        String a1 = cellAddress(row, col);
        return new RowError(a1, code.name(), ImportErrorMessages.of(code, args));
    }

    public static CouponImportException bad(String msg) {
        return new CouponImportException(HttpStatus.BAD_REQUEST, msg);
    }
}
