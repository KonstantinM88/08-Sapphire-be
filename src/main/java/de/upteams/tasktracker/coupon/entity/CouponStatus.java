package de.upteams.tasktracker.coupon.entity;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

public enum CouponStatus {
    UNUSED, USED;

    public static Optional<CouponStatus> getStatus(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        final String s = raw.trim();
        return Arrays.stream(values())
                .filter(v -> v.name().equalsIgnoreCase(s))
                .findFirst();
    }

    public static String getAllStatusNames() {
        return Arrays.stream(CouponStatus.values())
                .map(CouponStatus::name)
                .map(String::toUpperCase)
                .collect(Collectors.joining(", "));
    }
}
