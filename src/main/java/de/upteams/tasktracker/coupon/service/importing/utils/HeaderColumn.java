package de.upteams.tasktracker.coupon.service.importing.utils;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum HeaderColumn {
    CODE("Code", "code", 0),
    STATE("State", "state", 1),
    ISSUED("Issued", "issued", 2),
    EXPIRES("Expires", "expires", 3);

    private final String headerLabel;
    private final String key;
    private final int position;
}
