package com.dashboard.modules.fitness;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "workout_type")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutType extends LookupEntry {

    @Column(nullable = false, length = 64)
    private String icon;

    /** Unit for a workout's optional amount; null means duration only. */
    @Column(name = "amount_unit", length = 16)
    private String amountUnit;
}
