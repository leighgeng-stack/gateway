package ca.quarksys.gateway.config;

import ca.quarksys.gateway.ratelimiter.InfinispanRateLimiter;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class RateLimitFilter extends AbstractGatewayFilterFactory<RateLimitFilter.Config> {

    private final InfinispanRateLimiter rateLimiter;
    private final int rateLimitRequests;
    private final int rateLimitWindow;

    public RateLimitFilter(InfinispanRateLimiter rateLimiter) {
        super(Config.class);
        this.rateLimiter = rateLimiter;

        int requests = 100;
        int window = 60;
        try {
            String requestsStr = System.getenv().getOrDefault("RATE_LIMIT_REQUESTS", "100");
            String windowStr = System.getenv().getOrDefault("RATE_LIMIT_WINDOW", "60");
            requests = Integer.parseInt(requestsStr);
            window = Integer.parseInt(windowStr);
        } catch (NumberFormatException e) {
            // Use defaults if environment variables are invalid
        }
        this.rateLimitRequests = requests;
        this.rateLimitWindow = window;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            String userId = exchange.getAttribute("userId");
            if (userId == null) {
                return chain.filter(exchange);
            }

            String key = "rate_limit:" + userId;
            Duration windowDuration = Duration.ofSeconds(rateLimitWindow);

            return rateLimiter.checkRateLimit(key, rateLimitRequests, windowDuration)
                    .flatMap(decision -> {
                        if (!decision.allowed()) {
                            return buildRateLimitExceededResponse(exchange.getResponse(), decision);
                        }

                        addRateLimitHeaders(exchange.getResponse(), decision);
                        return chain.filter(exchange);
                    })
                    .onErrorResume(e -> chain.filter(exchange));
        };
    }

    private void addRateLimitHeaders(ServerHttpResponse response, InfinispanRateLimiter.RateLimitDecision decision) {
        response.getHeaders().set("X-RateLimit-Limit", String.valueOf(rateLimitRequests));
        int remaining = Math.max(rateLimitRequests - decision.requestCount(), 0);
        response.getHeaders().set("X-RateLimit-Remaining", String.valueOf(remaining));
        response.getHeaders().set("X-RateLimit-Reset",
                String.valueOf(decision.windowResetEpochMillis() / 1000));
    }

    private Mono<Void> buildRateLimitExceededResponse(ServerHttpResponse response,
                                                      InfinispanRateLimiter.RateLimitDecision decision) {
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().set("Content-Type", "application/json");
        addRateLimitHeaders(response, decision);

        long retryAfterSeconds = Math.max(1,
                (decision.windowResetEpochMillis() - System.currentTimeMillis()) / 1000);
        response.getHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));

        byte[] errorBytes = "{\"error\": \"Rate limit exceeded\"}".getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(errorBytes);
        return response.writeWith(Mono.just(buffer));
    }

    public static class Config {
        // Configuration properties if needed
    }
}

