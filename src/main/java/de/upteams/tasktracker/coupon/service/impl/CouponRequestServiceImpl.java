package de.upteams.tasktracker.coupon.service.impl;

import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.repository.CouponRequestRepository;
import de.upteams.tasktracker.coupon.service.CouponRequestService;
import de.upteams.tasktracker.coupon.utils.CouponRequestMapper;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CouponRequestServiceImpl implements CouponRequestService {

    private final CouponRequestRepository repository;

    public CouponRequestServiceImpl(CouponRequestRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public CouponRequest create(CouponRequestDto dto) {
        CouponRequest entity = CouponRequestMapper.toNewEntity(dto);
        return repository.save(entity);
    }
    @Override
    @Transactional(readOnly = true)
    public java.util.List<CouponRequest> findAll() {
        return repository.findAll(
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

}
