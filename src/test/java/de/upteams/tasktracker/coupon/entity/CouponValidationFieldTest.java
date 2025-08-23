package de.upteams.tasktracker.coupon.entity;

import de.upteams.tasktracker.coupon.constants.CouponValidationConstants;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Coupon entity field-level validation")
class CouponValidationFieldTest {

    Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    private Coupon valid() {
        return new Coupon(
                "ABC-123",
                CouponStatus.UNUSED,
                LocalDate.of(2025, 8, 1),
                LocalDate.of(2025, 8, 31)
        );
    }

    private static ConstraintViolation<Coupon> find(Set<ConstraintViolation<Coupon>> v, String field) {
        return v.stream().filter(cv -> cv.getPropertyPath().toString().equals(field)).findFirst().orElse(null);
    }

    @Test
    @DisplayName("Valid entity passes validation")
    void validEntityPasses() {
        Coupon c = valid();
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Code must not be blank")
    void codeNotBlank() {
        Coupon c = valid();
        c.setCode("   ");
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "code");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Code is required");
    }

    @Test
    @DisplayName("Code must not be null")
    void codeNotNull() {
        Coupon c = valid();
        c.setCode(null);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "code");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Code is required");
    }

    @Test
    @DisplayName("Code length must be <= max")
    void codeMaxLength() {
        String over = "X".repeat(CouponValidationConstants.CODE_MAX_LENGTH + 1);
        Coupon c = valid();
        c.setCode(over);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "code");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Code is too long (max " + CouponValidationConstants.CODE_MAX_LENGTH + " chars)");
    }

    @Test
    @DisplayName("Status must not be null")
    void statusNotNull() {
        Coupon c = valid();
        c.setStatus(null);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "status");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Status is required");
    }

    @Test
    @DisplayName("Issued date must not be null")
    void issuedNotNull() {
        Coupon c = valid();
        c.setIssuedDate(null);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "issuedDate");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Issued date is required");
    }

    @Test
    @DisplayName("Expires date must not be null")
    void expiresNotNull() {
        Coupon c = valid();
        c.setExpireDate(null);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        ConstraintViolation<Coupon> v = find(violations, "expireDate");
        assertThat(v).isNotNull();
        assertThat(v.getMessage()).isEqualTo("Expires date is required");
    }

    @Test
    @DisplayName("Boundary length equals max is valid")
    void boundaryLengthValid() {
        String atMax = "X".repeat(CouponValidationConstants.CODE_MAX_LENGTH);
        Coupon c = valid();
        c.setCode(atMax);
        Set<ConstraintViolation<Coupon>> violations = validator.validate(c);
        assertThat(violations).isEmpty();
    }
}
