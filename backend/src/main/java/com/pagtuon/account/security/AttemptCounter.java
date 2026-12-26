package com.pagtuon.account.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts attempts per key. The count starts with the first attempt and is forgotten one window later.
 *
 * <p>Counts live in memory, which is right for a single API instance. Several instances would need shared storage.
 */
class AttemptCounter {

    private final int max;
    private final Cache<String, AtomicInteger> counts;

    AttemptCounter(RateLimitProperties.Limit limit) {
        this.max = limit.max();
        this.counts = Caffeine.newBuilder().expireAfterWrite(limit.window()).maximumSize(100_000).build();
    }

    /** Counts this attempt and tells whether it is still within the limit. */
    boolean tryAcquire(String key) {
        return counts.get(key, k -> new AtomicInteger()).incrementAndGet() <= max;
    }

    /** Whether the key has used up its limit. Unlike {@link #tryAcquire}, this does not count. */
    boolean isExhausted(String key) {
        AtomicInteger count = counts.getIfPresent(key);
        return count != null && count.get() >= max;
    }

    /** Forgets the key's count. */
    void reset(String key) {
        counts.invalidate(key);
    }
}
