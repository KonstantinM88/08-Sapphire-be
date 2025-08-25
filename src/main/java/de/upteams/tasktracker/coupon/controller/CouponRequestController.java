package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.dto.CouponRequestResponseDto;
import de.upteams.tasktracker.coupon.service.CouponRequestService;
import de.upteams.tasktracker.coupon.utils.CouponRequestMapper;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(path = "/api/v1/coupons", produces = MediaType.APPLICATION_JSON_VALUE)
public class CouponRequestController {

    private final CouponRequestService service;

    public CouponRequestController(CouponRequestService service) {
        this.service = service;
    }

    @PostMapping(path = "/request", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CouponRequestResponseDto> requestCoupon(@Valid @RequestBody CouponRequestDto dto) {
        var saved = service.create(dto);
        var body = CouponRequestMapper.toResponseDto(saved);
        var location = URI.create("/api/v1/coupons/" + saved.getId());
        return ResponseEntity.created(location).body(body);
    }
    @GetMapping
    public List<CouponRequestResponseDto> listAll() {
        return service.findAll()
                .stream()
                .map(CouponRequestMapper::toResponseDto)
                .toList();
    }

}
