package de.upteams.tasktracker.coupon.model;

import de.upteams.tasktracker.coupon.entity.Coupon;
import org.mapstruct.Mapper;

import java.util.List;


@Mapper(componentModel = "spring")
public interface CouponMapper {
    CouponDto toDto(Coupon entity);
    List<CouponDto> toDtoList(List<Coupon> entities);
}
