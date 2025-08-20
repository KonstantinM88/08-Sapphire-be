package de.upteams.tasktracker.coupon.utils;


import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.model.RequestStatus;


import java.time.LocalDateTime;


public class CouponRequestMapper {


    private CouponRequestMapper() {}


    /**
     * Create a CouponRequest in a valid state (no setters/builders).
     * Business rule: newly created requests are PENDING with createdAt = now.
     */
    public static CouponRequest toNewEntity(CouponRequestDto dto) {
        return new CouponRequest(
                dto.firstName(),
                dto.lastName(),
                dto.group(),
                dto.email(),
                dto.comment(),
                RequestStatus.PENDING,
                java.time.LocalDateTime.now()
        );
    }
}
