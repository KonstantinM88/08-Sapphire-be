package de.upteams.tasktracker.coupon.utils;

import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.dto.CouponRequestResponseDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.model.RequestStatus;

import java.time.LocalDateTime;

public class CouponRequestMapper {

    private CouponRequestMapper() {}

    public static CouponRequest toNewEntity(CouponRequestDto dto) {
        if (dto == null) return null;
        return new CouponRequest(
                dto.firstName(),
                dto.lastName(),
                dto.group(),
                dto.email(),
                dto.comment(),
                RequestStatus.PENDING,
                LocalDateTime.now()
        );
    }

    public static CouponRequestResponseDto toResponseDto(CouponRequest entity) {
        if (entity == null) return null;
        return new CouponRequestResponseDto(
                entity.getId(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getGroup(),
                entity.getEmail(),
                entity.getComment(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}
