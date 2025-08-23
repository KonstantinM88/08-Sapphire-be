package de.upteams.tasktracker.coupon.service.importing;

import de.upteams.tasktracker.coupon.dto.CouponResponseDto;
import de.upteams.tasktracker.coupon.dto.CouponRowDto;
import de.upteams.tasktracker.coupon.entity.Coupon;
import de.upteams.tasktracker.coupon.entity.CouponStatus;
import de.upteams.tasktracker.coupon.persistence.CouponRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CouponService.saveCoupons(...) with batch duplicate check.
 */
@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository repository;

    @InjectMocks
    private CouponService service;

    // Fixed "today" to make tests deterministic
    private final LocalDate fixedToday = LocalDate.of(2025, 8, 23);
    private final Clock fixedClock = Clock.fixed(fixedToday.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    @BeforeEach
    void injectFixedClock() throws Exception {
        // CouponService has: private final Clock clock = Clock.systemDefaultZone();
        // We replace it with a fixed clock for deterministic tests.
        Field f = CouponService.class.getDeclaredField("clock");
        f.setAccessible(true);
        f.set(service, fixedClock);
    }

    @Test
    @DisplayName("Saves only UNUSED with expires >= today and not existing in DB; returns mapped DTOs")
    void savesOnlyValidNonExistingAndReturnsDtos() {
        // given
        var dtoKeepToday = new CouponRowDto("KEEP-TODAY",
                fixedToday.minusDays(10), fixedToday, CouponStatus.UNUSED);
        var dtoKeepFuture = new CouponRowDto("KEEP-FUTURE",
                fixedToday.minusDays(20), fixedToday.plusDays(7), CouponStatus.UNUSED);

        var dtoSkipUsed = new CouponRowDto("SKIP-USED",
                fixedToday.minusDays(1), fixedToday.plusDays(1), CouponStatus.USED);
        var dtoSkipExpired = new CouponRowDto("SKIP-EXPIRED",
                fixedToday.minusDays(5), fixedToday.minusDays(1), CouponStatus.UNUSED);

        var dtoSkipExisting = new CouponRowDto("SKIP-EXISTING",
                fixedToday.minusDays(3), fixedToday.plusDays(2), CouponStatus.UNUSED);

        List<CouponRowDto> rows = Arrays.asList(dtoKeepToday, dtoKeepFuture, dtoSkipUsed, dtoSkipExpired, dtoSkipExisting, null);

        // repository: existing codes (one-shot)
        when(repository.findExistingCodes(new LinkedHashSet<>(Arrays.asList("KEEP-TODAY", "KEEP-FUTURE", "SKIP-EXISTING"))))
                .thenReturn(Set.of("SKIP-EXISTING"));

        // repository: saveAll returns persisted entities with IDs
        Coupon saved1 = mockCoupon(UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "KEEP-TODAY", dtoKeepToday.issued(), dtoKeepToday.expires(), CouponStatus.UNUSED);
        Coupon saved2 = mockCoupon(UUID.fromString("00000000-0000-0000-0000-000000000002"),
                "KEEP-FUTURE", dtoKeepFuture.issued(), dtoKeepFuture.expires(), CouponStatus.UNUSED);

        // capture saveAll argument to also validate pre-save size
        ArgumentCaptor<List<Coupon>> captor = ArgumentCaptor.forClass(List.class);
        when(repository.saveAll(captor.capture())).thenReturn(List.of(saved1, saved2));

        // when
        List<CouponResponseDto> out = service.saveCoupons(rows);

        // then: DB interactions
        verify(repository, times(1)).findExistingCodes(new LinkedHashSet<>(Arrays.asList("KEEP-TODAY", "KEEP-FUTURE", "SKIP-EXISTING")));
        verify(repository, times(1)).saveAll(anyList());
        verifyNoMoreInteractions(repository);

        // then: candidates to save (after filters and existing removal)
        List<Coupon> toSave = captor.getValue();
        assertThat(toSave).hasSize(2);
        // order is stable by insertion order (LinkedHashMap in service)
        assertThat(toSave.stream().map(Coupon::getCode)).containsExactly("KEEP-TODAY", "KEEP-FUTURE");

        // then: response mapping
        assertThat(out).hasSize(2);
        assertThat(out.stream().map(CouponResponseDto::code)).containsExactly("KEEP-TODAY", "KEEP-FUTURE");
        assertThat(out.stream().map(CouponResponseDto::status)).containsExactly(CouponStatus.UNUSED, CouponStatus.UNUSED);
        assertThat(out.stream().map(CouponResponseDto::issued)).containsExactly(dtoKeepToday.issued(), dtoKeepFuture.issued());
        assertThat(out.stream().map(CouponResponseDto::expires)).containsExactly(dtoKeepToday.expires(), dtoKeepFuture.expires());
        assertThat(out.stream().map(CouponResponseDto::id))
                .containsExactly("00000000-0000-0000-0000-000000000001",
                        "00000000-0000-0000-0000-000000000002");
    }

    @Test
    @DisplayName("Returns empty and does not hit repository when prefilter removes all rows")
    void emptyWhenPrefilterRemovesAll() {
        // given: all rows are invalid: USED or expires < today; also includes null
        var r1 = new CouponRowDto("X1", fixedToday.minusDays(1), fixedToday.minusDays(1), CouponStatus.UNUSED); // expired
        var r2 = new CouponRowDto("X2", fixedToday.minusDays(1), fixedToday.plusDays(1), CouponStatus.USED);    // wrong status
        List<CouponRowDto> rows = Arrays.asList(r1, r2, null);

        // when
        List<CouponResponseDto> out = service.saveCoupons(rows);

        // then
        assertThat(out).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Deduplicates input by code keeping the first occurrence; queries DB once")
    void deduplicatesInputKeepingFirst() {
        // given: two rows with the same code; the second must be dropped before DB call
        var first = new CouponRowDto("DUP-CODE",
                fixedToday.minusDays(3), fixedToday.plusDays(10), CouponStatus.UNUSED);
        var secondDifferentDates = new CouponRowDto("DUP-CODE",
                fixedToday.minusDays(100), fixedToday.plusDays(100), CouponStatus.UNUSED);
        var another = new CouponRowDto("ANOTHER",
                fixedToday.minusDays(5), fixedToday.plusDays(1), CouponStatus.UNUSED);

        // existing none
        when(repository.findExistingCodes(new LinkedHashSet<>(Arrays.asList("DUP-CODE", "ANOTHER"))))
                .thenReturn(Set.of());

        // return mocks for mapping
        Coupon savedA = mockCoupon(UUID.fromString("00000000-0000-0000-0000-0000000000AA"),
                "DUP-CODE", first.issued(), first.expires(), CouponStatus.UNUSED);
        Coupon savedB = mockCoupon(UUID.fromString("00000000-0000-0000-0000-0000000000BB"),
                "ANOTHER", another.issued(), another.expires(), CouponStatus.UNUSED);

        ArgumentCaptor<List<Coupon>> captor = ArgumentCaptor.forClass(List.class);
        when(repository.saveAll(captor.capture())).thenReturn(List.of(savedA, savedB));

        // when
        List<CouponResponseDto> out = service.saveCoupons(Arrays.asList(first, secondDifferentDates, another));

        // then: only one DB lookup with unique codes in insertion order
        verify(repository).findExistingCodes(new LinkedHashSet<>(Arrays.asList("DUP-CODE", "ANOTHER")));
        verify(repository).saveAll(anyList());
        verifyNoMoreInteractions(repository);

        // then: only 2 to save (duplicate removed)
        List<Coupon> toSave = captor.getValue();
        assertThat(toSave).hasSize(2);
        assertThat(toSave.stream().map(Coupon::getCode)).containsExactly("DUP-CODE", "ANOTHER");

        // then: response has both, in order
        assertThat(out.stream().map(CouponResponseDto::code)).containsExactly("DUP-CODE", "ANOTHER");
    }

    @Test
    @DisplayName("Boundary: expires == today is allowed; expires < today is rejected early")
    void boundaryOnExpires() {
        var keepToday = new CouponRowDto("TODAY",
                fixedToday.minusDays(2), fixedToday, CouponStatus.UNUSED);
        var skipPast = new CouponRowDto("PAST",
                fixedToday.minusDays(2), fixedToday.minusDays(1), CouponStatus.UNUSED);

        when(repository.findExistingCodes(new LinkedHashSet<>(List.of("TODAY"))))
                .thenReturn(Set.of());

        Coupon saved = mockCoupon(UUID.fromString("00000000-0000-0000-0000-0000000000CC"),
                "TODAY", keepToday.issued(), keepToday.expires(), CouponStatus.UNUSED);

        when(repository.saveAll(anyList())).thenReturn(List.of(saved));

        // when
        List<CouponResponseDto> out = service.saveCoupons(Arrays.asList(keepToday, skipPast));

        // then
        verify(repository).findExistingCodes(new LinkedHashSet<>(List.of("TODAY")));
        verify(repository).saveAll(anyList());
        verifyNoMoreInteractions(repository);

        assertThat(out).hasSize(1);
        assertThat(out.get(0).code()).isEqualTo("TODAY");
        assertThat(out.get(0).expires()).isEqualTo(fixedToday);
    }

    @Test
    @DisplayName("Existing codes from DB are filtered out before save")
    void existingCodesAreFilteredOut() {
        var keep = new CouponRowDto("KEEP",
                fixedToday.minusDays(3), fixedToday.plusDays(1), CouponStatus.UNUSED);
        var existing = new CouponRowDto("EXIST",
                fixedToday.minusDays(3), fixedToday.plusDays(1), CouponStatus.UNUSED);

        when(repository.findExistingCodes(new LinkedHashSet<>(Arrays.asList("KEEP", "EXIST"))))
                .thenReturn(Set.of("EXIST"));

        Coupon saved = mockCoupon(UUID.fromString("00000000-0000-0000-0000-0000000000DD"),
                "KEEP", keep.issued(), keep.expires(), CouponStatus.UNUSED);

        ArgumentCaptor<List<Coupon>> captor = ArgumentCaptor.forClass(List.class);
        when(repository.saveAll(captor.capture())).thenReturn(List.of(saved));

        // when
        List<CouponResponseDto> out = service.saveCoupons(Arrays.asList(keep, existing));

        // then
        List<Coupon> toSave = captor.getValue();
        assertThat(toSave).hasSize(1);
        assertThat(toSave.get(0).getCode()).isEqualTo("KEEP");

        assertThat(out).hasSize(1);
        assertThat(out.get(0).code()).isEqualTo("KEEP");

        verify(repository).findExistingCodes(new LinkedHashSet<>(Arrays.asList("KEEP", "EXIST")));
        verify(repository).saveAll(anyList());
        verifyNoMoreInteractions(repository);
    }

    @Test
    @DisplayName("Null list argument results in NullPointerException (documents current contract)")
    void nullListThrowsNpe() {
        Assertions.assertThrows(NullPointerException.class, () -> service.saveCoupons(null));
        verifyNoInteractions(repository);
    }


    /**
     * Create a mocked Coupon entity with desired getters.
     * Service maps via: getId(), getCode(), getIssuedDate(), getExpireDate(), getStatus()
     */
    private Coupon mockCoupon(UUID id, String code, LocalDate issued, LocalDate expires, CouponStatus status) {
        Coupon c = mock(Coupon.class);
        when(c.getId()).thenReturn(id);
        when(c.getCode()).thenReturn(code);
        // adapt to entity API used by CouponResponseDto
        when(c.getIssuedDate()).thenReturn(issued);
        when(c.getExpireDate()).thenReturn(expires);
        when(c.getStatus()).thenReturn(status);
        return c;
    }
}
