package io.github.empty7k.alocahub.security;

public interface RateLimitStore {

    int incrementAndGet(String key, long windowMillis);
}
