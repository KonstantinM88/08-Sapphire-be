package de.upteams.tasktracker.coupon.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import de.upteams.tasktracker.coupon.model.RequestStatus;

public record CouponRequestResponseDto(
        UUID id,
        String firstName,
        String lastName,
        String group,
        String email,
        String comment,
        RequestStatus status,
        LocalDateTime createdAt
) {}
