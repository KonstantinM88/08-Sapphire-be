package de.upteams.tasktracker.coupon.persistence;

import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    Optional<Coupon> findByCode(String code);

    /** Для импорта: быстро проверяем, какие коды уже есть в БД. */
    @Query("select c.code from Coupon c where c.code in :codes")
    Set<String> findExistingCodes(@Param("codes") Collection<String> codes);

    /** Первый доступный купон: ещё не использован и не просрочен. */
    Optional<Coupon> findFirstByStatusAndExpireDateGreaterThanEqualOrderByIssuedDateAsc(
            CouponStatus status, LocalDate today
    );

    /** Удобно для статистики на админ-странице (необязательно, но полезно). */
    long countByStatus(CouponStatus status);

    /** Сколько «доступных» купонов (UNUSED и не просрочены) — тоже для дашборда. */
    long countByStatusAndExpireDateGreaterThanEqual(CouponStatus status, LocalDate today);
}
