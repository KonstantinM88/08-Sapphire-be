package de.upteams.tasktracker.coupon.service.importing.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellReference;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelRowReader.normalize;

public class ExcelValueParser {

    private static final List<DateTimeFormatter> DATE_FMT = List.of(
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .parseLenient()
                    .appendPattern("MMM d, uuuu")
                    .toFormatter(Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM d,uuuu", Locale.ENGLISH),
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd.MM.uuuu")
    );

    public static final Locale LOCALE = Locale.ROOT;
    public static final char NON_BREAKING_SPACE = '\u00A0';
    static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    public static String getString(Row r, int col, DataFormatter fmt, FormulaEvaluator eval) {
        if (col < 0) {
            return null;
        }
        Cell c = r.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (c == null) {
            return null;
        }
        String v = fmt.formatCellValue(c, eval);
        v = normalize(v);
        return v.isEmpty() ? null : v;
    }

    public static LocalDate getDate(Row r, int col, FormulaEvaluator eval, DataFormatter fmt) {
        if (col < 0) {
            return null;
        }
        Cell c = r.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (c == null) {
            return null;
        }

        if (c.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(c)) {
            return c.getLocalDateTimeCellValue().toLocalDate();
        }
        if (c.getCellType() == CellType.FORMULA) {
            CellType t = eval.evaluateFormulaCell(c);
            if (t == CellType.NUMERIC && DateUtil.isCellDateFormatted(c)) {
                return c.getLocalDateTimeCellValue().toLocalDate();
            }
        }

        String s = normalize(fmt.formatCellValue(c, eval));
        if (s.isEmpty()) {
            return null;
        }

        for (var f : DATE_FMT) {
            try {
                return LocalDate.parse(s, f);
            } catch (Exception ignore) {
            }
        }
        try {
            double v = Double.parseDouble(s.replace(',', '.'));
            if (DateUtil.isValidExcelDate(v)) return DateUtil.getLocalDateTime(v).toLocalDate();
        } catch (Exception ignore) {
        }
        return null;
    }

    public static String cellAddress(Row row, Integer col) {
        if (row == null || col == null || col < 0) {
            return "";
        }
        return new CellReference(row.getRowNum(), col).formatAsString();
    }
}
