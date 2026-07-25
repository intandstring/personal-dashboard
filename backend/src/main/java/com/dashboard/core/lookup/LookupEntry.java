package com.dashboard.core.lookup;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Shared shape of every lookup table: a stable {@code code} primary key plus
 * display metadata. Modules subclass this and add {@code @Entity/@Table}.
 */
@MappedSuperclass
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class LookupEntry {

    @Id
    @Column(length = 32)
    private String code;

    @Column(nullable = false, length = 64)
    private String label;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** Pre-selected in forms; independent of display order. */
    @Column(name = "is_default", nullable = false)
    private boolean isDefault;
}
