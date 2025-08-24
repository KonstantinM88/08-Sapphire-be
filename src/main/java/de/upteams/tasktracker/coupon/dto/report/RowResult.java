package de.upteams.tasktracker.coupon.dto.report;

import java.util.List;

public record RowResult<T>(int rowNumber,
                           T data,
                           List<RowError> errors) {
}