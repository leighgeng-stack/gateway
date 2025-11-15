package ca.quarksys.gateway.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class RateLimitFilter extends AbstractGatewayFilterFactory<RateLimitFilter.Config> {

    @Autowired
    private ReactiveRedisTemplate<String, String> redisTemplate;

    private final int rateLimitRequests;
    private final int rateLimitWindow;

    public RateLimitFilter() {
        super(Config.class);
        // Default values, can be overridden via environment variables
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
                // If no userId, allow request (shouldn't happen if JWT filter runs first)
                return chain.filter(exchange);
            }

            String key = "rate_limit:" + userId;
            return redisTemplate.opsForValue().increment(key)
                    .flatMap(count -> {
                        if (count == 1) {
                            // Set expiration on first request
                            return redisTemplate.expire(key, Duration.ofSeconds(rateLimitWindow))
                                    .then(Mono.just(count));
                        }
                        return Mono.just(count);
                    })
                    .flatMap(count -> {
                        if (count != null && count > rateLimitRequests) {
                            // Rate limit exceeded
                            ServerHttpResponse response = exchange.getResponse();
                            response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                            response.getHeaders().add("Content-Type", "application/json");
                            byte[] errorBytes = "{\"error\": \"Rate limit exceeded\"}".getBytes(StandardCharsets.UTF_8);
                            DataBuffer buffer = response.bufferFactory().wrap(errorBytes);
                            return response.writeWith(Mono.just(buffer));
                        }
                        // Continue with the request
                        return chain.filter(exchange);
                    })
                    .onErrorResume(e -> {
                        // If Redis is unavailable, allow request (fail open)
                        return chain.filter(exchange);
                    });
        };
    }

    public static class Config {
        // Configuration properties if needed
    }
}

