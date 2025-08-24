package de.upteams.tasktracker.coupon.service.importing;

import de.upteams.tasktracker.coupon.dto.CouponResponseDto;
import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.dto.report.ImportErrorCode;
import de.upteams.tasktracker.coupon.dto.report.ImportReport;
import de.upteams.tasktracker.coupon.dto.report.RowError;
import de.upteams.tasktracker.coupon.dto.report.RowResult;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import de.upteams.tasktracker.coupon.exception.CouponImportException;
import de.upteams.tasktracker.coupon.service.importing.utils.HeaderColumn;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelRowReader.*;
import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelValidation.*;
import static de.upteams.tasktracker.coupon.service.importing.utils.ExcelValueParser.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponExcelImporter {

    private final CouponService couponService;

    public ImportReport<CouponRowDto> read(InputStream in, String fileName) {
        var started = LocalDateTime.now();
        final DataFormatter fmt = new DataFormatter(LOCALE, true);

        try (Workbook wb = WorkbookFactory.create(in)) {
            final Sheet sheet = requireSheet(wb);
            final FormulaEvaluator eval = wb.getCreationHelper().createFormulaEvaluator();

            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw bad("Sheet is empty");
            }
            validateHeader(header, fmt);

            int firstDataRow = header.getRowNum() + 1;

            final List<RowResult<CouponRowDto>> couponRowResults = new ArrayList<>();
            for (int rowIndex = firstDataRow; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isRowVisuallyBlank(row, fmt, eval)) {
                    continue;
                }

                final String codeCellValue = getString(row, HeaderColumn.CODE.getPosition(), fmt, eval);
                final String stateCellValue = getString(row, HeaderColumn.STATE.getPosition(), fmt, eval);
                final String issuedCellValue = getString(row, HeaderColumn.ISSUED.getPosition(), fmt, eval);
                final String expiresCellValue = getString(row, HeaderColumn.EXPIRES.getPosition(), fmt, eval);


                if (isBusinessEmpty(codeCellValue, stateCellValue, issuedCellValue, expiresCellValue)) {
                    continue;
                }

                List<RowError> errors = new ArrayList<>();
                if (isBlank(codeCellValue)) {
                    errors.add(err(row,
                            HeaderColumn.CODE.getPosition(),
                            ImportErrorCode.CODE_REQUIRED)
                    );
                }
                if (isBlank(stateCellValue)) {
                    errors.add(err(row,
                            HeaderColumn.STATE.getPosition(),
                            ImportErrorCode.STATUS_REQUIRED)
                    );
                }
                if (issuedCellValue == null) {
                    errors.add(err(row,
                                    HeaderColumn.ISSUED.getPosition(),
                                    ImportErrorCode.ISSUED_REQUIRED
                            )
                    );
                }
                if (expiresCellValue == null) {
                    errors.add(err(row,
                                    HeaderColumn.EXPIRES.getPosition(),
                                    ImportErrorCode.ISSUED_REQUIRED
                            )
                    );
                }

                final CouponStatus status = parseStatus(stateCellValue);
                if (status == null) {
                    errors.add(err(row,
                            HeaderColumn.STATE.getPosition(),
                            ImportErrorCode.STATUS_INVALID,
                            stateCellValue, CouponStatus.getAllStatusNames()));
                }

                final LocalDate issuedDate = getDate(row, HeaderColumn.ISSUED.getPosition(), eval, fmt);
                if (issuedDate == null) {
                    errors.add(err(row,
                            HeaderColumn.ISSUED.getPosition(),
                            ImportErrorCode.ISSUED_INVALID,
                            issuedCellValue));
                }

                final LocalDate expiresDate = getDate(row, HeaderColumn.EXPIRES.getPosition(), eval, fmt);
                if (expiresDate == null) {
                    errors.add(err(row,
                            HeaderColumn.EXPIRES.getPosition(),
                            ImportErrorCode.EXPIRES_INVALID,
                            expiresCellValue));
                }

                final CouponRowDto dto = errors.isEmpty()
                        ? new CouponRowDto(codeCellValue, issuedDate, expiresDate, status)
                        : null;

                couponRowResults.add(new RowResult<>(
                        (rowIndex + 1),
                        dto,
                        List.copyOf(errors)));
            }

            int errorCount = (int) couponRowResults.parallelStream().map(RowResult::errors).mapToLong(List::size).sum();

            // TODO(strategy):
            // Temporary persistence decision.
            // In the future we must define a clear persistence strategy:
            //  - ALL_OR_NOTHING: save only if the whole file has no errors (single transaction).
            //  - APPROVAL_REQUIRED: stage parsed rows, persist only after manager approval.
            //  - PARTIAL_SAVE: persist only valid rows, skip invalid ones.
            //
            // Depending on the chosen strategy we will refactor this flow.
            // For now we save only when errorCount == 0.
            if (errorCount == 0) {
                List<CouponRowDto> couponRowDtos = couponRowResults
                        .stream()
                        .map(RowResult::data)
                        .filter(Objects::nonNull)
                        .toList();
                List<CouponResponseDto> saveResult = couponService.saveCoupons(couponRowDtos);
                log.debug("Saved Rows: {}", saveResult);
            }

            return new ImportReport<>(
                    "v0.01",
                    "Import coupons",
                    fileName,
                    started,
                    LocalDateTime.now(),
                    couponRowResults.size(),
                    errorCount,
                    List.copyOf(couponRowResults)
            );
        } catch (CouponImportException e) {
            throw e;
        } catch (Exception e) {
            throw bad("Failed to read Excel: " + e.getMessage());
        }
    }
}