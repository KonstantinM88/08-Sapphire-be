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

@Schema(name = "CouponRow", description = "Single coupon row parsed from Excel")
public interface CouponImportController {


    @Operation(
            summary = "Import coupons from Excel (XLSX)",
            description = """
                    Accepts a single-sheet .xlsx with the header in the first row:\n
                    Code | State | Issued | Expires.\n
                    Dates can be Excel dates or text (2025-08-10, 10.08.2025, Aug 10, 2025).\n
                    Only .xlsx files are accepted.\n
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
                            examples = {@ExampleObject(
                                    name = "Import with errors report example",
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
                            ),
                                    @ExampleObject(
                                            name = "Import without errors report example",
                                            value = """
                                                    {
                                                      "reportVersion": "v0.01",
                                                      "importName": "Import coupons",
                                                      "sourceFileName": "coupons.xlsx",
                                                      "startedAt": "2025-08-22T12:00:00",
                                                      "finishedAt": "2025-08-22T12:00:01",
                                                      "rowsInFile": 3,
                                                      "errorCount": 0,
                                                      "rows": [
                                                        {
                                                          "rowNumber": 1,
                                                          "data": {
                                                            "code": "ABC123",
                                                            "issued": "2025-08-01",
                                                            "expires": "2025-08-31",
                                                            "status": "UNUSED"
                                                          },
                                                          "errors": [
                                                          ]
                                                        },
                                                        {
                                                          "rowNumber": 2,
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
                                    ),
                                    @ExampleObject(
                                            name = "Import valid headers no rows",
                                            value = """
                                                    {
                                                      "reportVersion": "v0.01",
                                                      "importName": "Import coupons",
                                                      "sourceFileName": "test_empty.xlsx",
                                                      "startedAt": "2025-08-23T14:37:42.751808",
                                                      "finishedAt": "2025-08-23T14:37:44.2059948",
                                                      "rowsInFile": 0,
                                                      "errorCount": 0,
                                                      "rows": []
                                                    }
                                                    """
                                    )
                            })
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input or Excel read failure",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = ErrorResponseDto.class),
                            examples = {
                                    @ExampleObject(name = "Empty file", value = """
                                            {
                                              "timestamp": "2025-04-26T10:00:00",
                                              "status": 400,
                                              "error": "Forbidden",
                                              "message": "File is empty",
                                              "path": "/api/v1/coupon/import"
                                            }
                                            """),
                                    @ExampleObject(name = "Wrong extension", value = """
                                            {
                                              "timestamp": "2025-04-26T10:00:00",
                                              "status": 400,
                                              "error": "Forbidden",
                                              "message": "Only .xlsx files are accepted",
                                              "path": "/api/v1/coupon/import"
                                            }
                                            """),
                                    @ExampleObject(name = "No sheets", value = """
                                            {
                                              "timestamp": "2025-04-26T10:00:00",
                                              "status": 400,
                                              "error": "Forbidden",
                                              "message": "Workbook has no sheets",
                                              "path": "/api/v1/coupon/import"
                                            }
                                            """),
                                    @ExampleObject(name = "Header mismatch", value = """
                                            {
                                              "timestamp": "2025-04-26T10:00:00",
                                              "status": 400,
                                              "error": "Forbidden",
                                              "message": "Invalid header at column 2: expected 'State', got 'Status'",
                                              "path": "/api/v1/coupon/import"
                                            }
                                            """)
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
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(type = "string", format = "binary")
                    )
            )
            @RequestPart("file")
            MultipartFile file) throws Exception;
}
