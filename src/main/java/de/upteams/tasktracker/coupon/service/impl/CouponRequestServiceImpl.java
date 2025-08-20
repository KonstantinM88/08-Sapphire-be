package de.upteams.tasktracker.coupon.service.impl;


import de.upteams.tasktracker.coupon.dto.CouponRequestDto;
import de.upteams.tasktracker.coupon.model.CouponRequest;
import de.upteams.tasktracker.coupon.model.RequestStatus;
import de.upteams.tasktracker.coupon.repository.CouponRequestRepository;
import de.upteams.tasktracker.coupon.service.CouponRequestService;
import de.upteams.tasktracker.coupon.utils.CouponRequestMapper;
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
        CouponRequest entity = new CouponRequest(
                dto.firstName(),
                dto.lastName(),
                dto.group(),
                dto.email(),
                dto.comment(),
                RequestStatus.PENDING,
                java.time.LocalDateTime.now()
        );
        return repository.save(entity);
    }
}