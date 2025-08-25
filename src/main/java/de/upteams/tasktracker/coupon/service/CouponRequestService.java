package de.upteams.tasktracker.coupon.service;


import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;

import java.util.List;


public interface CouponRequestService {
    CouponRequest create(CouponRequestDto dto);
    List<CouponRequest> findAll();
}
