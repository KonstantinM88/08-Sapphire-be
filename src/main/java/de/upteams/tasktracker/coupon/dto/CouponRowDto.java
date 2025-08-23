package de.upteams.tasktracker.coupon.dto;

import de.upteams.tasktracker.coupon.constants.CouponValidationConstants;
import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(name = "CouponRow", description = "Single coupon row parsed from Excel")
public record CouponRowDto(
        @Schema(description = "Coupon code", example = "ABC-123-XYZ",
                maxLength = CouponValidationConstants.CODE_MAX_LENGTH,
                requiredMode = Schema.RequiredMode.REQUIRED)
        String code,

        @Schema(description = "Issue date (ISO-8601)", example = "2025-08-01",
                requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate issued,

        @Schema(description = "Expiration date (ISO-8601)", example = "2025-08-31",
                requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate expires,

        @Schema(description = "Coupon status", example = "UNUSED",
                requiredMode = Schema.RequiredMode.REQUIRED)
        CouponStatus status
) {

    public Coupon toEntity() {
        return new Coupon(code, status, issued, expires);
    }
}