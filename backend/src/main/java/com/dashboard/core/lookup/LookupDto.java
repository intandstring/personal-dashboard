package com.dashboard.core.lookup;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One row of a lookup table — the allowed values for a field, owned by the
 * database rather than by a Java enum. Modules needing extra columns declare
 * their own DTO instead of widening this one.
 *
 * @param icon name of a lucide icon the frontend maps to a component, or null
 *             when the value is rendered as text only
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LookupDto(String code, String label, String icon, boolean isDefault) {
}
