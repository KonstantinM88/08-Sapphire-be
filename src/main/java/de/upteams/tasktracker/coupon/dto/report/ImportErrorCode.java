package de.upteams.tasktracker.coupon.dto.report;

public enum ImportErrorCode {
    // file/header
    FILE_NO_SHEETS,
    SHEET_EMPTY,
    HEADER_MISSING,
    HEADER_INVALID_AT,
    INVALID_EXCEL,
    READ_FAILED,

    // row/cell
    //REQUIRED
    CODE_REQUIRED,
    STATUS_REQUIRED,
    ISSUED_REQUIRED,
    EXPIRES_REQUIRED,
    //invalid
    STATUS_INVALID,
    ISSUED_INVALID,
    EXPIRES_INVALID,
    DATE_PARSE_FAILED
}

