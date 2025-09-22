package de.upteams.tasktracker.coupon.model;

public enum CouponStatus {
    UNUSED, // ещё не выдан
    USED    // уже выдан (в UI "EXPIRED" считается вычисляемым по дате)
}
