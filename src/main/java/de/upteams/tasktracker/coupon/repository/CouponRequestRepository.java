package de.upteams.tasktracker.coupon.repository;


import de.upteams.tasktracker.coupon.model.CouponRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;


public interface CouponRequestRepository extends JpaRepository<CouponRequest, UUID> {
}
