package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.dto.report.ImportReport;
import de.upteams.tasktracker.coupon.service.importing.CouponExcelImporter;
import de.upteams.tasktracker.exception.handling.exceptions.common.RestApiException;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1/coupon/import")
@AllArgsConstructor
public class CouponImportControllerImpl implements CouponImportController {

    private static final Pattern XLSX_EXT = Pattern.compile("(?i)\\.xlsx$");

    private final CouponExcelImporter reader;

    @Override
    public ImportReport<CouponRowDto> importCoupons(@RequestPart("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RestApiException(HttpStatus.BAD_REQUEST, "File is empty");
        }
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("");
        if (!XLSX_EXT.matcher(name).find()) {
            throw new RestApiException(HttpStatus.BAD_REQUEST, "Only .xlsx files are accepted");
        }


        try (InputStream in = file.getInputStream()) {
            return reader.read(in, file.getOriginalFilename());
        } catch (IOException e) {
            throw new RestApiException(HttpStatus.BAD_REQUEST, "Failed to read Excel file");
        }
    }
}
