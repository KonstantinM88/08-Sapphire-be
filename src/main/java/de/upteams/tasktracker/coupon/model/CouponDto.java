package de.upteams.tasktracker.coupon.model;

import java.time.LocalDate;
import java.util.UUID;

public record CouponDto(
        UUID id,
        String code,
        String status,       // имя ENUM (UNUSED/USED)
        LocalDate issuedDate,
        LocalDate expireDate
) {}
