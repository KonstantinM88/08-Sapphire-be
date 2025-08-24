package de.upteams.tasktracker.coupon.dto.report;

public record RowError(String cellAddress,
                       String code,
                       String message) {
}
