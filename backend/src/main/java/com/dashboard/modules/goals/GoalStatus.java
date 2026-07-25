package com.dashboard.modules.goals;

import com.dashboard.core.lookup.LookupEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "goal_status")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GoalStatus extends LookupEntry {

    /** Goals in this status are what the Goals widget lists by default. */
    public static final String ACTIVE = "ACTIVE";
}
