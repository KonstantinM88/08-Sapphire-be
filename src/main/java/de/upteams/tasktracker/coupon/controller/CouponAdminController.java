package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.service.CouponAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
public class CouponAdminController {

    private final CouponAdminService service;

    /** DTO для отклонения */
    public record RejectDto(String reason) {}

    /** DTO для одобрения (комментарий необязателен) */
    public record ApproveDto(String note) {}

    @PutMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void reject(@PathVariable UUID id,
                       @RequestBody(required = false) RejectDto body) {
        service.reject(id, body != null ? body.reason() : null);
    }

    @PutMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void approve(@PathVariable UUID id,
                        @RequestBody(required = false) ApproveDto body) {
        service.approve(id, body != null ? body.note() : null);
    }
}
