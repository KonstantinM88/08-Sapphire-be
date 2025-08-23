package de.upteams.tasktracker.coupon.dto;

import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public record CouponResponseDto(
        @Schema(description = "Unique identifier of the coupon",
                example = "123e4567-e89b-12d3-a456-426614174000")
        String id,

        @Schema(description = "Coupon code",
                example = "ABC-123-XYZ")
        String code,

        @Schema(description = "Issue date (ISO-8601)",
                example = "2025-08-01")
        LocalDate issued,

        @Schema(description = "Expiration date (ISO-8601)",
                example = "2025-08-31")
        LocalDate expires,

        @Schema(description = "Coupon status",
                example = "UNUSED")
        CouponStatus status
) {
    public static List<CouponResponseDto> from(List<Coupon> coupons) {
        return coupons.stream()
                .map(CouponResponseDto::from)
                .collect(Collectors.toList());
    }

    public static CouponResponseDto from(Coupon coupon) {
        return new CouponResponseDto(
                coupon.getId().toString(),
                coupon.getCode(),
                coupon.getIssuedDate(),
                coupon.getExpireDate(),
                coupon.getStatus()
        );
    }
}
