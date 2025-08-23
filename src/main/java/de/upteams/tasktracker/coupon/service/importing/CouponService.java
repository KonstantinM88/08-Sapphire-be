package de.upteams.tasktracker.coupon.service.importing;

import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.persistence.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponService {


    private final CouponRepository repository;

    @Transactional
    public void saveCoupons(List<CouponRowDto> rows) {
        List<Coupon> coupons = rows.stream()
                .map(CouponRowDto::toEntity)
                .toList();
        repository.saveAll(coupons);
    }
}
