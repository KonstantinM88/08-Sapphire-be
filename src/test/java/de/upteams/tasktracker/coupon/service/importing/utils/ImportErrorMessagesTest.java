package de.upteams.tasktracker.coupon.service.importing.utils;

import de.upteams.tasktracker.coupon.dto.report.ImportErrorCode;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class ImportErrorMessagesTest {

    @Test
    @DisplayName("Every error code returns a non-empty message")
    void everyCodeHasMessage() {
        for (ImportErrorCode code : ImportErrorCode.values()) {
            String msg = ImportErrorMessages.of(code, "X", "Y", "Z");
            assertThat(msg)
                    .as("Message for code %s", code)
                    .isNotNull()
                    .isNotBlank();
        }
    }

    @Test
    @DisplayName("HEADER_MISSING formats header name")
    void headerMissingFormatsPlaceholder() {
        String msg = ImportErrorMessages.of(ImportErrorCode.HEADER_MISSING, "Issued");
        assertThat(msg).isEqualTo("Missing required header: 'Issued'");
    }

    @Test
    @DisplayName("HEADER_INVALID_AT formats column index and values")
    void headerInvalidAtFormatsAllArgs() {
        String msg = ImportErrorMessages.of(ImportErrorCode.HEADER_INVALID_AT, 2, "State", "Status");
        assertThat(msg).isEqualTo("Invalid header at column 2: expected 'State', got 'Status'");
    }

    @Test
    @DisplayName("STATUS_INVALID lists allowed values")
    void statusInvalidListsAllowed() {
        String currentValue = "currentValue";
        String msg = ImportErrorMessages.of(ImportErrorCode.STATUS_INVALID, currentValue, CouponStatus.getAllStatusNames());
        assertThat(msg).isEqualTo("Invalid status. Current value: '" + currentValue + "', allowed: " + CouponStatus.getAllStatusNames());
    }

    @Test
    @DisplayName("DATE_PARSE_FAILED includes original text")
    void dateParseFailedIncludesOriginal() {
        String msg = ImportErrorMessages.of(ImportErrorCode.DATE_PARSE_FAILED, "Aug  10, 2025");
        assertThat(msg).isEqualTo("Unable to parse date: 'Aug  10, 2025'");
    }

    @Test
    @DisplayName("File-level errors format correctly")
    void fileLevelErrorsFormat() {
        assertThat(ImportErrorMessages.of(ImportErrorCode.FILE_NO_SHEETS)).isEqualTo("Workbook has no sheets");
        assertThat(ImportErrorMessages.of(ImportErrorCode.SHEET_EMPTY)).isEqualTo("Sheet is empty");
        assertThat(ImportErrorMessages.of(ImportErrorCode.INVALID_EXCEL, "bad stream"))
                .isEqualTo("Invalid Excel file: bad stream");
        assertThat(ImportErrorMessages.of(ImportErrorCode.READ_FAILED, "boom"))
                .isEqualTo("Failed to read Excel: boom");
    }
}
