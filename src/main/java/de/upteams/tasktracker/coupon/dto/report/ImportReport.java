package de.upteams.tasktracker.coupon.dto.report;

import java.time.LocalDateTime;
import java.util.List;

public record ImportReport<T>(
        String reportVersion,
        String importName,
        String sourceFileName,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        int rowsInFile,
        int errorCount,
        List<RowResult<T>> rows
) {
}