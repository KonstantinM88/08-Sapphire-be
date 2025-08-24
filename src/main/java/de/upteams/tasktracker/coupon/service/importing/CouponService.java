package de.upteams.tasktracker.coupon.service.importing;

import de.upteams.tasktracker.coupon.dto.CouponResponseDto;
import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import de.upteams.tasktracker.coupon.persistence.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponService {

    private final CouponRepository repository;
    private final Clock clock = Clock.systemDefaultZone();

    @Transactional
    public List<CouponResponseDto> saveCoupons(List<CouponRowDto> rows) {

        log.debug("Total read rows: {}", rows.size());
        LocalDate today = LocalDate.now(clock);

        List<CouponRowDto> prefiltered = rows.stream()
                .filter(Objects::nonNull)
                .filter(r -> r.status() == CouponStatus.UNUSED)
                .filter(r -> !r.expires().isBefore(today))
                .toList();

        if (prefiltered.isEmpty()) {
            log.debug("No candidates after prefiltering");
            return Collections.emptyList();
        }

        Map<String, CouponRowDto> byCode = prefiltered.stream()
                .collect(Collectors.toMap(
                        CouponRowDto::code,
                        Function.identity(),
                        (a, b) -> a,
                        LinkedHashMap::new
                ));

        Set<String> candidateCodes = byCode.keySet();
        Set<String> existing = candidateCodes.isEmpty()
                ? Set.of()
                : repository.findExistingCodes(candidateCodes);

        List<Coupon> toSave = byCode.values().stream()
                .filter(dto -> !existing.contains(dto.code()))
                .map(CouponRowDto::toEntity)
                .toList();

        log.debug("Entities to save: {}", toSave.size());
        return CouponResponseDto.from(repository.saveAll(toSave));
    }
}
