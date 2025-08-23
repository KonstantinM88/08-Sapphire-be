package de.upteams.tasktracker.coupon.persistence;

import de.upteams.tasktracker.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    Optional<Coupon> findByCode(String code);

    @Query("select c.code from Coupon c where c.code in :codes")
    Set<String> findExistingCodes(@Param("codes") Collection<String> codes);
}
