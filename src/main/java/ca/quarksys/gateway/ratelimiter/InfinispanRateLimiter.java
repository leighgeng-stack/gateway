package ca.quarksys.gateway.ratelimiter;

import org.infinispan.client.hotrod.RemoteCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
public class InfinispanRateLimiter {

    private static final Logger LOGGER = LoggerFactory.getLogger(InfinispanRateLimiter.class);
    private static final int MAX_UPDATE_ATTEMPTS = 10;

    private final RemoteCache<String, String> cache;

    public InfinispanRateLimiter(RemoteCache<String, String> cache) {
        this.cache = cache;
    }

    public Mono<RateLimitDecision> checkRateLimit(String key, int maxRequests, Duration window) {
        Assert.hasText(key, "rate limit key must not be blank");
        Assert.notNull(window, "rate limit window must not be null");
        if (maxRequests <= 0) {
            return Mono.just(new RateLimitDecision(true, 0, System.currentTimeMillis(), window.toMillis()));
        }

        return Mono.fromCallable(() -> attemptUpdate(key, maxRequests, window))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private RateLimitDecision attemptUpdate(String key, int maxRequests, Duration window) {
        long now = System.currentTimeMillis();
        long windowMillis = Math.max(1L, window.toMillis());

        for (int attempt = 0; attempt < MAX_UPDATE_ATTEMPTS; attempt++) {
            String serializedState = cache.get(key);
            RateLimitState state = RateLimitState.from(serializedState);

            if (state == null || now - state.windowStartMillis() >= windowMillis) {
                RateLimitState freshState = new RateLimitState(now, 1);
                if (state == null) {
                    String previous = cache.putIfAbsent(key, freshState.serialize(), windowMillis, TimeUnit.MILLISECONDS);
                    if (previous == null) {
                        return new RateLimitDecision(true, 1, now, windowMillis);
                    }
                    continue;
                } else {
                    boolean replaced = cache.replace(key, serializedState, freshState.serialize(), windowMillis, TimeUnit.MILLISECONDS);
                    if (replaced) {
                        return new RateLimitDecision(true, 1, now, windowMillis);
                    }
                    continue;
                }
            }

            int nextCount = state.count() + 1;
            RateLimitState next = new RateLimitState(state.windowStartMillis(), nextCount);
            boolean replaced = cache.replace(key, serializedState, next.serialize(), windowMillis, TimeUnit.MILLISECONDS);
            if (replaced) {
                boolean allowed = nextCount <= maxRequests;
                return new RateLimitDecision(allowed, nextCount, state.windowStartMillis(), windowMillis);
            }
        }

        LOGGER.warn("Failed to update rate limiter after {} attempts for key {}", MAX_UPDATE_ATTEMPTS, key);
        // Fail open
        return new RateLimitDecision(true, 1, now, window.toMillis());
    }

    public record RateLimitDecision(boolean allowed, int requestCount, long windowStartMillis, long windowDurationMillis) {
        public long windowResetEpochMillis() {
            return windowStartMillis + windowDurationMillis;
        }
    }

    private record RateLimitState(long windowStartMillis, int count) {
        private String serialize() {
            return windowStartMillis + ":" + count;
        }

        private static RateLimitState from(String serialized) {
            if (serialized == null || serialized.isBlank()) {
                return null;
            }
            String[] parts = serialized.split(":", 2);
            if (parts.length != 2) {
                return null;
            }
            try {
                long windowStart = Long.parseLong(parts[0]);
                int currentCount = Integer.parseInt(parts[1]);
                return new RateLimitState(windowStart, currentCount);
            } catch (NumberFormatException ex) {
                LOGGER.warn("Unable to parse rate limit state '{}'", serialized, ex);
                return null;
            }
        }
    }
}

