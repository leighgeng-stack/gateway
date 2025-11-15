# PrivyBot Gateway

Spring Cloud Gateway service for authentication and rate limiting.

## Features

- JWT validation using Keycloak OAuth2 Resource Server
- Rate limiting via Redis
- Header injection for downstream services (user info, Stripe IDs)
- CORS support
- Health check endpoints

## Prerequisites

- **JDK 21 or higher** (required for compilation)
- Gradle 8.9 or higher (or use the included Gradle wrapper: `./gradlew`)

**Note**: If you don't have JDK 21 locally, you can use Docker to build the gateway:
```bash
docker build -t privybot-gateway .
```

## Configuration

Set environment variables:
- `KEYCLOAK_URL` - Keycloak base URL (default: http://localhost:8090)
- `KEYCLOAK_REALM` - Keycloak realm name (default: privybot)
- `KEYCLOAK_CLIENT_ID` - Client ID for audience validation (default: spa-client)
- `REDIS_HOST` - Redis host (default: localhost)
- `REDIS_PORT` - Redis port (default: 6379)
- `REDIS_PASSWORD` - Redis password (optional)
- `RATE_LIMIT_REQUESTS` - Max requests per window (default: 100)
- `RATE_LIMIT_WINDOW` - Rate limit window in seconds (default: 60)
- `CORS_ORIGINS` - Comma-separated list of allowed origins

## Building

```bash
./gradlew clean build
```

## Running

```bash
java -jar build/libs/gateway-1.0.0.jar
```

Or using Gradle:

```bash
./gradlew bootRun
```

## Docker

```bash
docker build -t privybot-gateway .
docker run -p 8080:8080 privybot-gateway
```

## Routes

- `/api/**` - Backend API (requires authentication)
- `/` - Frontend (no authentication)
- `/realms/**` - Keycloak (no authentication)
- `/health` - Health check (no authentication)
- `/api/webhooks/stripe` - Stripe webhook (no authentication)

## Headers Added to Requests

- `X-User-Id` - Keycloak subject (UUID) for the authenticated user
- `X-User-Email` - Preferred email/username extracted from the token
- `X-Role` - User role (admin/user)
- `X-Stripe-Customer-Id` - Stripe customer ID from JWT
- `X-Stripe-Client-Id` - Stripe client ID from JWT

