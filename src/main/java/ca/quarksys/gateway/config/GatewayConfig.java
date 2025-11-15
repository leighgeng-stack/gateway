package ca.quarksys.gateway.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private UserInfoFilter userInfoFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Actuator health check (no auth required) - must be first
                .route("actuator-health", r -> r
                        .path("/actuator/health")
                        .uri("http://backend:8000"))
                
                // Backend health check (no auth required)
                .route("health", r -> r
                        .path("/health")
                        .uri("http://backend:8000"))
                
                // Stripe webhook (no auth required) - must come before /api/**
                .route("stripe-webhook", r -> r
                        .path("/api/webhooks/stripe")
                        .uri("http://backend:8000"))
                
                // Keycloak routes (pass through without auth)
                .route("keycloak", r -> r
                        .path("/realms/**", "/auth/**")
                        .uri("http://keycloak:8080"))
                
                // Backend API routes (requires auth) - must come after webhook
                .route("backend-api", r -> r
                        .path("/api/**")
                        .filters(f -> f
                                .filter(userInfoFilter.apply(new UserInfoFilter.Config()))
                                .filter(rateLimitFilter.apply(new RateLimitFilter.Config()))
                        )
                        .uri("http://backend:8000"))
                
                // Frontend routes (catch-all for static files, no auth) - must be last
                // Routes are matched in order, so this only matches if no previous routes matched
                .route("frontend", r -> r
                        .path("/**")
                        .uri("http://frontend:80"))
                
                .build();
    }
}

