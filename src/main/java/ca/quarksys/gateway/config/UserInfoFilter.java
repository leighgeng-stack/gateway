package ca.quarksys.gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class UserInfoFilter extends AbstractGatewayFilterFactory<UserInfoFilter.Config> {

    public UserInfoFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            return ReactiveSecurityContextHolder.getContext()
                    .map(ctx -> ctx.getAuthentication())
                    .cast(Authentication.class)
                    .flatMap(auth -> {
                        if (auth != null && auth.getPrincipal() instanceof Jwt) {
                            Jwt jwt = (Jwt) auth.getPrincipal();
                            
                            // Extract user info from JWT
                            String userId = jwt.getSubject();
                            String email = jwt.getClaimAsString("email");
                            if (email == null) {
                                email = jwt.getClaimAsString("preferred_username");
                            }
                            
                            // Extract roles
                            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
                            @SuppressWarnings("unchecked")
                            List<String> roles = realmAccess != null && realmAccess.get("roles") != null ? 
                                (List<String>) realmAccess.get("roles") : List.of();
                            String role = roles.contains("admin") ? "admin" : "user";
                            
                            // Extract Stripe info
                            String stripeCustomerId = jwt.getClaimAsString("stripe_customer_id");
                            String stripeClientId = jwt.getClaimAsString("stripe_client_id");
                            
                            // Store userId in exchange attributes for rate limiting
                            String rateLimitId = userId != null ? userId : email;
                            if (rateLimitId != null) {
                                exchange.getAttributes().put("userId", rateLimitId);
                            }
                            
                            // Add headers to the request
                            ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                                    .header("X-User-Id", userId != null ? userId : (email != null ? email : ""))
                                    .header("X-Role", role)
                                    .header("X-User-Email", email != null ? email : "")
                                    .header("X-Stripe-Customer-Id", stripeCustomerId != null ? stripeCustomerId : "")
                                    .header("X-Stripe-Client-Id", stripeClientId != null ? stripeClientId : "")
                                    .build();
                            
                            return chain.filter(exchange.mutate().request(modifiedRequest).build());
                        }
                        return chain.filter(exchange);
                    })
                    .switchIfEmpty(chain.filter(exchange));
        };
    }

    public static class Config {
        // Configuration properties if needed
    }
}

