# PAYSA — Payment Orchestration & Wallet Platform

PAYSA is a simulated Indian payment orchestration and wallet backend built with **Java 17**, **Spring Boot 3**, **PostgreSQL**, **Redis**, **Apache Kafka**, and **Docker**. It models wallet, payment, refund, and merchant settlement flows in **INR** with strict idempotency, concurrency control, and an immutable double-entry ledger.

## Key Features

- **Wallet, Payment, Refund & Merchant APIs (INR):** Supports customer wallets, top-ups, merchant onboarding, payment orchestration (`WALLET`, `UPI`, `CARD`, `NET_BANKING`), and full/partial refunds.
- **Idempotency & Double-Spend Prevention:** Enforces `Idempotency-Key` headers with payload fingerprinting (`SHA-256`) and deterministic pessimistic write locking (`PESSIMISTIC_WRITE`) ordered by wallet UUID to prevent deadlocks and race conditions.
- **Immutable Double-Entry Ledger:** Every money movement writes balanced `DEBIT` and `CREDIT` entries summing to zero inside a single ACID transaction, backed by Flyway schema constraints and audit trails.
- **Functional Error Handling:** Uses an immutable `Result<T, E>` monad (`Success` / `Failure`) in domain services for explicit, predictable error propagation without exception-driven control flow.
- **Event-Driven Architecture (Kafka):** Publishes `PaymentEvent` records (`PAYMENT_SUCCEEDED`, `PAYMENT_FAILED`, `REFUND_SUCCEEDED`, `WALLET_CREDITED`) for asynchronous webhook fan-out and analytics.
- **Redis Caching & Rate Limiting:** Caches wallet balance reads and enforces atomic token-bucket rate limiting via a Lua script (`X-RateLimit-Remaining`).
- **Provider Reliability & Webhooks:** Uses Resilience4j retries and circuit breakers around simulated PSP calls, and dispatches `HMAC-SHA256` signed webhook payloads (`X-Paysa-Signature`).

## Architecture Overview

```text
Client / Merchant
       │
       ▼
RateLimitFilter (Redis Lua Token Bucket)
       │
       ▼
REST Controllers (Idempotency-Key Header)
       │
       ├──► IdempotencyService (PostgreSQL + SHA-256 Request Hash)
       ├──► PaymentService ──► PaymentProviderClient (Resilience4j Retry + CircuitBreaker)
       ├──► WalletService / RefundService (Ordered PESSIMISTIC_WRITE Locks)
       ├──► LedgerService (Immutable Balanced Double-Entry Postings)
       ├──► AuditService (Structured Audit Trail)
       └──► PaymentEventProducer ──► Kafka (paysa.payment.events)
                                          │
                                          ▼
                                 PaymentEventConsumer ──► WebhookService (HMAC-SHA256)
```

## Tech Stack

- **Language & Framework:** Java 17, Spring Boot 3.3.4, Spring Data JPA, Spring Kafka, Spring Data Redis
- **Database & Migrations:** PostgreSQL 16, Flyway
- **Resilience & Observability:** Resilience4j, Spring Actuator, Prometheus metrics, Springdoc OpenAPI (Swagger UI)
- **Containerization & Testing:** Docker, Docker Compose, JUnit 5, Mockito, k6

## Quick Start

### 1. Start Infrastructure & Application with Docker Compose

```bash
cp .env.example .env
docker compose up --build
```

Services started:
- **PAYSA API:** `http://localhost:8080`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Actuator Health:** `http://localhost:8080/actuator/health`
- **PostgreSQL:** `localhost:5432`
- **Redis:** `localhost:6379`
- **Kafka:** `localhost:9092`

### 2. Run Locally (with infra in Docker)

```bash
docker compose up -d postgres redis kafka
mvn spring-boot:run
```

### 3. Run Unit Tests

```bash
mvn test
```

## Core API Endpoints

| Method | Endpoint | Header | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/wallets` | — | Create an INR customer wallet |
| `GET` | `/api/v1/wallets/{walletId}` | — | Fetch wallet details & balance (cached) |
| `POST` | `/api/v1/wallets/{walletId}/topups` | `Idempotency-Key` | Credit INR funds to a wallet |
| `POST` | `/api/v1/merchants` | — | Onboard a merchant & settlement wallet |
| `POST` | `/api/v1/payments` | `Idempotency-Key` | Initiate and process an INR payment |
| `GET` | `/api/v1/payments/{paymentId}` | — | Retrieve payment status |
| `POST` | `/api/v1/refunds` | `Idempotency-Key` | Process a full or partial refund |
| `GET` | `/api/v1/ledger/transactions/{txRef}` | — | Fetch balanced double-entry ledger entries |
| `POST` | `/api/v1/webhooks` | — | Register a merchant webhook endpoint |

## Sample Payment Flow

```bash
# 1. Create a wallet
curl -s -X POST http://localhost:8080/api/v1/wallets \
  -H "Content-Type: application/json" \
  -d '{"ownerId":"cust_001","ownerName":"Aarav Verma"}'

# 2. Top up wallet with 5000.00 INR
curl -s -X POST http://localhost:8080/api/v1/wallets/<WALLET_ID>/topups \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: topup-001" \
  -d '{"amount":5000.00,"reference":"UPI-REF-1001"}'

# 3. Create a merchant
curl -s -X POST http://localhost:8080/api/v1/merchants \
  -H "Content-Type: application/json" \
  -d '{"merchantCode":"MRC_ACME","businessName":"Acme Retail India"}'

# 4. Execute a payment
curl -s -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: pay-001" \
  -d '{
    "walletId":"<WALLET_ID>",
    "merchantId":"<MERCHANT_ID>",
    "amount":1250.00,
    "method":"WALLET",
    "description":"Order #1042"
  }'
```

## Load Testing

A k6 load-test script targeting 5,000+ requests/sec and 500 concurrent virtual users is provided under `load-test/paysa-load-test.js`:

```bash
k6 run load-test/paysa-load-test.js
```

## Project Structure

- `config/` — Kafka, Redis, OpenAPI, and Web configuration
- `common/` — Functional `Result<T, E>` monad, immutable `ApiError`, and global exception handler
- `domain/` — JPA entities and enums (wallets, merchants, payments, refunds, immutable ledger)
- `service/` — Core orchestration, idempotency, rate limiting, double-entry ledger, webhooks
- `kafka/` — Event payloads, producer, and consumer
- `filter/` — Redis token-bucket rate-limit servlet filter
- `controller/` — Versioned REST endpoints (`/api/v1/...`)
- `db/migration/` — Flyway PostgreSQL schema migration

## Author

**Sanatan Sharma** — [GitHub](https://github.com/sanatan0x9) · [LinkedIn](https://www.linkedin.com/in/sanatan-sharma-20171434b)
