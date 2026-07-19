package com.dashboard.core.lookup;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/**
 * Shared shape of every lookup table: a stable {@code code} primary key plus
 * display metadata. Modules subclass this and add {@code @Entity/@Table}.
 */
@MappedSuperclass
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

    protected LookupEntry() {
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isDefault() {
        return isDefault;
    }
}
