package io.github.empty7k.alocahub.security;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryRateLimitStore implements RateLimitStore {

    private static final int CLEANUP_EVERY_OPERATIONS = 256;
    private static final int MAX_ENTRIES_BEFORE_CLEANUP = 10_000;

    private final Clock clock;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicLong operations = new AtomicLong();

    public InMemoryRateLimitStore() {
        this(Clock.systemUTC());
    }

    public InMemoryRateLimitStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public int incrementAndGet(String key, long windowMillis) {
        long agora = clock.millis();
        long ops = operations.incrementAndGet();
        if (ops % CLEANUP_EVERY_OPERATIONS == 0 || counters.size() > MAX_ENTRIES_BEFORE_CLEANUP) {
            evictExpired(windowMillis);
        }

        WindowCounter counter = counters.compute(key, (k, existente) -> {
            if (existente == null || agora - existente.windowStart >= windowMillis) {
                return new WindowCounter(agora, new AtomicInteger(1));
            }
            existente.count.incrementAndGet();
            return existente;
        });
        return counter.count.get();
    }

    int evictExpired(long windowMillis) {
        long agora = clock.millis();
        AtomicInteger removidos = new AtomicInteger();
        counters.entrySet().removeIf(entry -> {
            if (agora - entry.getValue().windowStart >= windowMillis) {
                removidos.incrementAndGet();
                return true;
            }
            return false;
        });
        return removidos.get();
    }

    int size() {
        return counters.size();
    }

    private record WindowCounter(long windowStart, AtomicInteger count) {
    }
}
