package de.upteams.tasktracker.coupon.service;


import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;


public interface CouponRequestService {
    CouponRequest create(CouponRequestDto dto);
}
