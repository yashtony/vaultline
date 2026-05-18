# Vaultline API (Backend)

Java 17 + Spring Boot 3.2 REST API powering the Vaultline Android client.

## Quick start

```bash
mvn spring-boot:run     # requires Postgres on localhost:5432
# or
docker build -t vaultline-api . && docker run -p 8080:8080 vaultline-api
```

## Run tests

```bash
mvn verify
```

Tests run against in-memory H2 in PostgreSQL-compatibility mode, so no external services are needed.

## Configuration

All configuration is in `src/main/resources/application.yml`. The values that matter in production override via environment variables:

| Env var               | Purpose                                              |
| --------------------- | ---------------------------------------------------- |
| `DATABASE_URL`        | JDBC URL of the Postgres instance                    |
| `DATABASE_USER`       | DB user                                              |
| `DATABASE_PASSWORD`   | DB password                                          |
| `JWT_SECRET`          | Base64-encoded HMAC-SHA-256 secret (≥ 256 bits)      |
| `PORT`                | HTTP port (default 8080)                             |

> **Never** ship the default `JWT_SECRET` to production. Generate a fresh one with `openssl rand -base64 64`.

## Project layout

See [the top-level README](../README.md) for the full tour. The interesting reads are:

* [`service/TransferService.java`](src/main/java/com/yashtony/vaultline/service/TransferService.java) — the money-movement pipeline, idempotency, locking, ledger
* [`config/SecurityConfig.java`](src/main/java/com/yashtony/vaultline/config/SecurityConfig.java) — stateless JWT setup
* [`security/JwtService.java`](src/main/java/com/yashtony/vaultline/security/JwtService.java) — token issuance + validation
* [`db/migration/V1__init.sql`](src/main/resources/db/migration/V1__init.sql) — schema with indexes
