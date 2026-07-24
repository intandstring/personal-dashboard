package com.dashboard.core.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class TtlCacheTest {

    /** A clock the test moves by hand, so cache expiry needs no sleeping. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-07-24T10:00:00Z");

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @Test
    void secondCallWithinTtlIsServedFromCache() {
        MutableClock clock = new MutableClock();
        TtlCache<String, Integer> cache = new TtlCache<>(clock, Duration.ofMinutes(10), 100);
        AtomicInteger loads = new AtomicInteger();

        Integer first = cache.get("key", () -> loads.incrementAndGet());
        Integer second = cache.get("key", () -> loads.incrementAndGet());

        assertThat(first).isEqualTo(1);
        assertThat(second).isEqualTo(1);
        assertThat(loads).hasValue(1);
    }

    @Test
    void entryExpiresAfterTtlElapses() {
        MutableClock clock = new MutableClock();
        TtlCache<String, Integer> cache = new TtlCache<>(clock, Duration.ofMinutes(10), 100);
        AtomicInteger loads = new AtomicInteger();

        cache.get("key", () -> loads.incrementAndGet());
        clock.advance(Duration.ofMinutes(11));
        Integer afterExpiry = cache.get("key", () -> loads.incrementAndGet());

        assertThat(afterExpiry).isEqualTo(2);
        assertThat(loads).hasValue(2);
    }

    @Test
    void distinctKeysAreCachedSeparately() {
        MutableClock clock = new MutableClock();
        TtlCache<String, Integer> cache = new TtlCache<>(clock, Duration.ofMinutes(10), 100);
        AtomicInteger loads = new AtomicInteger();

        cache.get("a", () -> loads.incrementAndGet());
        cache.get("b", () -> loads.incrementAndGet());

        assertThat(loads).hasValue(2);
        assertThat(cache.size()).isEqualTo(2);
    }

    @Test
    void mapIsClearedOnTheCallThatFindsItPastMaxSize() {
        MutableClock clock = new MutableClock();
        TtlCache<String, Integer> cache = new TtlCache<>(clock, Duration.ofMinutes(10), 2);

        // The size check runs before the insert, so the map can briefly hold
        // one more than the cap — it's the *next* call that finds it over and
        // clears before storing its own entry.
        cache.get("a", () -> 1);
        cache.get("b", () -> 2);
        cache.get("c", () -> 3);
        assertThat(cache.size()).isEqualTo(3);

        cache.get("d", () -> 4);
        assertThat(cache.size()).isEqualTo(1);
    }
}
