package de.upteams.tasktracker.coupon.controller;


import de.upteams.tasktracker.coupon.dto.ApiMessageDto;
import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.service.CouponRequestService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping(path = "/api/v1/coupons", produces = MediaType.APPLICATION_JSON_VALUE)
public class CouponRequestController {


    private final CouponRequestService service;


    public CouponRequestController(CouponRequestService service) {
        this.service = service;
    }


    @PostMapping(path = "/request", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiMessageDto> requestCoupon(@Valid @RequestBody CouponRequestDto dto) {
        service.create(dto);
        return ResponseEntity.ok(new ApiMessageDto("Request accepted"));
    }
}