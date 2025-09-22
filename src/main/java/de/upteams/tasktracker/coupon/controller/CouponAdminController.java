package de.upteams.tasktracker.coupon.controller;

import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.service.CouponAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
public class CouponAdminController {

    private final CouponAdminService service;

    public record RejectDto(String reason) {}
    public record ApproveDto(String note) {}
    public record IssueResponse(String code) {}

    /** READ: список купонов (пул), чтобы не ломать существующий GET /coupons со "заявками". */
    @GetMapping("/pool")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Coupon> listCoupons() {
        return service.listCoupons();
    }

    /** Отклонить заявку */
    @PutMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void reject(@PathVariable UUID id,
                       @RequestBody(required = false) RejectDto body) {
        service.reject(id, body != null ? body.reason() : null);
    }

    /** Одобрить заявку */
    @PutMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void approve(@PathVariable UUID id,
                        @RequestBody(required = false) ApproveDto body) {
        service.approve(id, body != null ? body.note() : null);
    }

    /** Выслать/выпустить купон по одобренной заявке */
    @PostMapping("/{id}/issue")
    @PreAuthorize("hasRole('ADMIN')")
    public IssueResponse issue(@PathVariable UUID id) {
        String code = service.issue(id);
        return new IssueResponse(code);
    }

    /** Импорт купонов из CSV/XLSX (multipart/form-data; key=file) */
    @PostMapping(
            value = "/import",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('ADMIN')")
    public CouponAdminService.ImportResult importCoupons(@RequestPart("file") MultipartFile file) {
        return service.importCsv(file);
    }
}
