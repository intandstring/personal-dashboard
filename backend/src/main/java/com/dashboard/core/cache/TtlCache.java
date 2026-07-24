package com.dashboard.core.cache;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * A size-capped, time-to-live cache: {@code get} returns a cached value while
 * it's still fresh, otherwise calls {@code loader} and remembers the result.
 * Every upstream client in this app (weather, games, watching) shares this
 * exact shape — a request fires per debounced keystroke or per widget poll,
 * and the free-tier upstreams involved would rate-limit or bill for that
 * without one.
 *
 * <p>Stale entries are never revisited, so rather than evict individually the
 * whole map is cleared once it passes {@code maxSize} — cheaper than an LRU
 * and good enough for a single-user dashboard.
 */
public final class TtlCache<K, V> {

    private final Clock clock;
    private final Duration ttl;
    private final int maxSize;
    private final Map<K, Entry<V>> entries = new ConcurrentHashMap<>();

    public TtlCache(Clock clock, Duration ttl, int maxSize) {
        this.clock = clock;
        this.ttl = ttl;
        this.maxSize = maxSize;
    }

    /** Returns the cached value for {@code key} if still fresh, else loads, stores, and returns it. */
    public V get(K key, Supplier<V> loader) {
        Instant now = clock.instant();
        Entry<V> cached = entries.get(key);
        if (cached != null && cached.fetchedAt().plus(ttl).isAfter(now)) {
            return cached.value();
        }
        if (entries.size() > maxSize) {
            entries.clear();
        }
        V fresh = loader.get();
        entries.put(key, new Entry<>(fresh, now));
        return fresh;
    }

    public int size() {
        return entries.size();
    }

    private record Entry<V>(V value, Instant fetchedAt) {}
}
