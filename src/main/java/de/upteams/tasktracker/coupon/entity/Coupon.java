package de.upteams.tasktracker.coupon.entity;

import de.upteams.tasktracker.coupon.constants.CouponValidationConstants;
import de.upteams.tasktracker.utils.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;


@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
        name = "coupon",
        indexes = {
                @Index(name = "ux_coupon_code", columnList = "code", unique = true),
                @Index(name = "idx_coupon_status", columnList = "status") // добавили, как в model-версии
        }
)
public class Coupon extends BaseEntity {

    @NotBlank(message = "{coupon.code.notBlank}")
    @Size(max = CouponValidationConstants.CODE_MAX_LENGTH, message = "{coupon.code.size}")
    @Column(nullable = false, unique = true, length = CouponValidationConstants.CODE_MAX_LENGTH)
    private String code;

    @NotNull(message = "{coupon.status.notNull}")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CouponStatus status;

    @NotNull(message = "{coupon.issued.notNull}")
    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @NotNull(message = "{coupon.expires.notNull}")
    @Column(name = "expire_date", nullable = false)
    private LocalDate expireDate;

    /** Когда именно купон был выдан (помечен USED). */
    @Column(name = "used_at")
    private LocalDateTime usedAt;

    /** Какой заявке выдан купон (ID заявки). */
    @Column(name = "issued_to_request_id", columnDefinition = "BINARY(16)")
    private UUID issuedToRequestId;

    public Coupon(String code, CouponStatus status, LocalDate issuedDate, LocalDate expireDate) {
        this.code = code;
        this.status = status;
        this.issuedDate = issuedDate;
        this.expireDate = expireDate;
    }

    @PrePersist
    @PreUpdate
    private void normalize() {
        if (code != null) code = code.trim();
    }

    @Override
    public String toString() {
        return "Coupon{" +
                "id=" + getId() +
                ", code='" + code + '\'' +
                ", status=" + status +
                ", issuedDate=" + issuedDate +
                ", expireDate=" + expireDate +
                '}';
    }
}
