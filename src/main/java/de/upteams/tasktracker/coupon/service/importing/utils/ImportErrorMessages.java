package de.upteams.tasktracker.coupon.service.importing.utils;

import de.upteams.tasktracker.coupon.dto.report.ImportErrorCode;

public final class ImportErrorMessages {
    private ImportErrorMessages() {
    }

    public static String of(ImportErrorCode code, Object... args) {
        return switch (code) {
            case FILE_NO_SHEETS -> "Workbook has no sheets";
            case SHEET_EMPTY -> "Sheet is empty";
            case HEADER_MISSING -> String.format("Missing required header: '%s'", args);
            case HEADER_INVALID_AT -> String.format("Invalid header at column %s: expected '%s', got '%s'", args);
            case INVALID_EXCEL -> String.format("Invalid Excel file: %s", args);
            case READ_FAILED -> String.format("Failed to read Excel: %s", args);

            case CODE_REQUIRED -> "Code is required";
            case STATUS_REQUIRED -> "Status is required";
            case ISSUED_REQUIRED -> "Issued date is required";
            case EXPIRES_REQUIRED -> "Expires date is required";

            case STATUS_INVALID -> String.format("Invalid status. Current value: '%s', allowed: %s", args);
            case ISSUED_INVALID -> String.format("Invalid 'Issued' date, current value: '%s'", args);
            case EXPIRES_INVALID -> String.format("Invalid 'Expires' date, current value: '%s'", args);
            case DATE_PARSE_FAILED -> String.format("Unable to parse date: '%s'", args);
        };
    }
}

