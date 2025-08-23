package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.dto.report.ImportReport;
import de.upteams.tasktracker.exception.handling.response.ErrorResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

public interface CouponImportController {


    @Operation(
            summary = "Import coupons from Excel (XLSX)",
            description = """
                    Expects a single-sheet XLSX with header in the first row:
                    Code | State | Issued | Expires.
                    Dates can be Excel dates or text (e.g. 2025-08-10, 10.08.2025, Aug 10, 2025).
                    The response contains a per-row report with A1 cell addresses and error messages.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Import report",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ImportReport.class),
                            examples = @ExampleObject(
                                    name = "Import report example",
                                    value = """
                                            {
                                              "reportVersion": "v0.01",
                                              "importName": "Import coupons",
                                              "sourceFileName": "coupons.xlsx",
                                              "startedAt": "2025-08-22T12:00:00",
                                              "finishedAt": "2025-08-22T12:00:01",
                                              "rowsInFile": 3,
                                              "errorCount": 2,
                                              "rows": [
                                                {
                                                  "rowNumber": 7,
                                                  "data": null,
                                                  "errors": [
                                                    { "cell": "A7", "code": "CODE_REQUIRED", "message": "Code is required" },
                                                    { "cell": "B7", "code": "STATUS_INVALID", "message": "Invalid status, allowed: USED, UNUSED" }
                                                  ]
                                                },
                                                {
                                                  "rowNumber": 8,
                                                  "data": {
                                                    "code": "ABC123",
                                                    "issued": "2025-08-01",
                                                    "expires": "2025-08-31",
                                                    "status": "UNUSED"
                                                  },
                                                  "errors": []
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid Excel file or header mismatch",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponseDto.class),
                            examples = {
                                    @ExampleObject(
                                            name = "No sheets",
                                            value = """
                                                    {"status":400,"error":"Workbook has no sheets"}
                                                    """
                                    ),
                                    @ExampleObject(
                                            name = "Header mismatch",
                                            value = """
                                                    {"status":400,"error":"Invalid header at column 2: expected 'State', got 'Status'"}
                                                    """
                                    )
                            }
                    )
            )
    })
    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    ImportReport<CouponRowDto> importCoupons(
            @io.swagger.v3.oas.annotations.Parameter(
                    description = "XLSX file (single sheet) with header: Code | State | Issued | Expires",
                    required = true,
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(type = "string", format = "binary"))
            )
            @RequestPart("file")
            MultipartFile file) throws Exception;
}
