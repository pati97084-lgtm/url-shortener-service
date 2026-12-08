# url-shortener-service

[![CI](https://github.com/pati97084-lgtm/url-shortener-service/actions/workflows/ci.yml/badge.svg)](https://github.com/pati97084-lgtm/url-shortener-service/actions/workflows/ci.yml)

A multi-tenant URL shortener API. Applications get an API key, create short links
(random or custom aliases) with optional expiry dates and click limits, and read
per-link analytics. The public `GET /{code}` endpoint does the redirecting.

## Features

- **API keys per client.** An admin creates clients and receives each key exactly
  once; only a SHA-256 hash is stored. Keys can be revoked at any time.
- **Random or custom codes.** Random codes are 7 base-62 characters from
  `SecureRandom`. Custom aliases are validated, checked for collisions and kept away
  from reserved paths such as `api`, `admin` and `actuator`.
- **Safe destinations.** Only absolute `http`/`https` URLs are accepted; links back to
  the shortener itself and to blocked hosts (and their subdomains) are refused.
- **Expiry and click limits.** A link stops redirecting with `410 Gone` once it is
  disabled, expired or has used its clicks. Clicks are counted with one conditional
  `UPDATE`, so concurrent requests cannot overshoot a limit.
- **Privacy-friendly analytics.** Each click stores only the day, referring host,
  browser family, device type and country (from the `CF-IPCountry` header): no IP
  addresses or raw user agents. Stats cover the last N days with daily totals and
  top referrers, browsers, devices and countries.
- **Rate limiting.** Each client has a token bucket (default 60 requests a minute)
  with `X-RateLimit-Limit` / `X-RateLimit-Remaining` headers and `429` plus
  `Retry-After` when exhausted.
- **Bulk import.** Up to 100 links per request, with per-item results so one bad row
  does not fail the batch.
- **Tenant isolation.** A client can only see and change its own links; other
  clients' links answer `404`.

## Tech stack

Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator), Hibernate, Flyway,
PostgreSQL (H2 for local runs and tests), springdoc-openapi, JUnit 5, AssertJ, MockMvc.

## Running locally

```bash
mvn spring-boot:run
```

The default profile uses in-memory H2 and the admin token `local-admin-token`.
Swagger UI: http://localhost:8080/swagger-ui.html

With PostgreSQL:

```bash
docker compose up --build
```

## Quick start

```bash
# 1. Create an API client (the key is only shown once)
curl -s -X POST localhost:8080/admin/clients \
  -H 'X-Admin-Token: local-admin-token' -H 'Content-Type: application/json' \
  -d '{"name": "Marketing site"}'

# 2. Shorten a URL
curl -s -X POST localhost:8080/api/links \
  -H 'X-API-Key: sk_...' -H 'Content-Type: application/json' \
  -d '{"url": "https://example.com/spring-sale", "alias": "spring-sale", "maxClicks": 1000}'

# 3. Follow it
curl -i localhost:8080/spring-sale

# 4. Look at the numbers
curl -s 'localhost:8080/api/links/spring-sale/stats?days=7' -H 'X-API-Key: sk_...'
```

## API overview

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| `GET` | `/{code}` | none | Redirect (`302`), `404` unknown, `410` disabled/expired/used up |
| `POST` | `/api/links` | API key | Create a link |
| `POST` | `/api/links/bulk` | API key | Create up to 100 links |
| `GET` | `/api/links?q=&page=&size=` | API key | List your links, newest first |
| `GET` | `/api/links/{code}` | API key | Link details and status |
| `PATCH` | `/api/links/{code}` | API key | Change destination, title, expiry, click limit or active flag |
| `DELETE` | `/api/links/{code}` | API key | Delete a link and its clicks |
| `GET` | `/api/links/{code}/stats?days=30` | API key | Click statistics |
| `POST` | `/admin/clients` | admin token | Create an API client |
| `GET` | `/admin/clients` | admin token | List clients |
| `POST` | `/admin/clients/{id}/revoke` | admin token | Revoke a client's key |

Errors use RFC 9457 problem details (`application/problem+json`).

## Configuration

| Property | Env (prod) | Default | Meaning |
|----------|------------|---------|---------|
| `shortener.base-url` | `BASE_URL` | `http://localhost:8080` | Public address used in `shortUrl` |
| `shortener.admin-token` | `ADMIN_TOKEN` | `local-admin-token` | Admin API secret; leave empty to disable `/admin` |
| `shortener.code-length` | | `7` | Length of random codes |
| `shortener.default-rate-limit-per-minute` | | `60` | Limit for new clients |
| `shortener.blocked-hosts` | | `localhost`, `127.0.0.1` | Destinations that cannot be shortened |

## Design notes

- Rate-limit buckets live in memory, so limits apply per instance. Running several
  instances behind a load balancer would call for a shared store such as Redis.
- Redirects are `302` with `Cache-Control: no-store` rather than `301`, so changing a
  link's destination takes effect immediately and every click is counted.
- `click_events.occurred_on` duplicates the UTC date of `occurred_at` so daily charts
  are a plain `GROUP BY` on an indexed column.

## Project layout

```
src/main/java/io/github/pati97084/shortener
├── client      API clients, key hashing, admin endpoints
├── link        links, code generation, URL validation, redirects
├── click       click events, user-agent parsing, statistics
├── ratelimit   token bucket rate limiter
├── web         interceptors and error handling
├── config      properties and beans
└── common      shared exceptions and paging
```

## License

MIT
