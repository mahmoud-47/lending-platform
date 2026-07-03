# Lending Platform

A microservices-based Java lending platform: loan product configuration, disbursement,
repayment, credit scoring, and event-driven notifications, built with Spring Boot 3.3 and
Spring Cloud.

## Contents

- [Setup Instructions](#setup-instructions)
  - [Prerequisites](#prerequisites)
  - [Running with Docker Compose](#running-with-docker-compose-recommended)
  - [Running Locally Without Docker](#running-locally-without-docker)
  - [Seed Data](#seed-data)
  - [Running Tests](#running-tests)
- [API Documentation](#api-documentation)
  - [Interactive API Docs (Swagger)](#interactive-api-docs-swagger)
  - [Trying It Out](#trying-it-out)
- [Architectural Overview](#architectural-overview)
  - [Technology Stack](#technology-stack)
  - [Services and Communication](#services-and-communication)
  - [System Diagram](#system-diagram)
  - [Observability](#observability)
  - [Connection and Thread Pools](#connection-and-thread-pools)
  - [Known Limitations](#known-limitations)
  - [Test Coverage](#test-coverage)
  - [Project Layout](#project-layout)

## Setup Instructions

### Prerequisites

- Docker and Docker Compose (recommended path)
- OR, to run without Docker: Java 21, Maven 3.9+, and local PostgreSQL 16 + RabbitMQ 3 instances

### Running with Docker Compose (recommended)

Copy `.env.example` to `.env` (the working defaults are fine for local use):

```bash
cp .env.example .env
docker compose up --build
```

This builds all seven services and starts Postgres (with all five databases created
automatically via `infra/postgres-init`), RabbitMQ, Zipkin, Prometheus, Grafana, and the
platform itself. First build downloads a fair amount (base images + Maven dependencies), so
expect several minutes on a cold cache; subsequent builds are much faster.

Every application service defines a `HEALTHCHECK` against its own `/actuator/health`, and
`depends_on` conditions use `service_healthy` rather than `service_started` throughout, so
`api-gateway` and every service that talks to Eureka only start once what they depend on is
actually accepting traffic, not merely running.

Once it's up:
- API entry point: `http://localhost:8080`
- Eureka dashboard: `http://localhost:8761`
- RabbitMQ management UI: `http://localhost:15672` (guest/guest)
- Zipkin: `http://localhost:9411`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (admin/admin)

To send real emails via the EMAIL notification channel, set `MAIL_USERNAME` and `MAIL_PASSWORD`
in `.env` (e.g. a Mailtrap sandbox inbox). Without them, EMAIL sends fail gracefully and are
recorded as `FAILED` in `notification_logs`; nothing else in the platform depends on it.

All other values in `.env` (database credentials, RabbitMQ credentials, host ports, the JWT
signing secret, Grafana's admin password) are safe local defaults; change them for anything
beyond local/demo use.

To stop everything: `docker compose down` (add `-v` to also drop the Postgres volume).

### Running Locally Without Docker

Each service reads its infrastructure locations from environment variables with sensible
`localhost` defaults (see each service's `application.yml`), so with Postgres and RabbitMQ
running locally you can just:

```bash
mvn -pl service-registry spring-boot:run   # start first
mvn -pl auth-service spring-boot:run
mvn -pl product-service spring-boot:run
mvn -pl customer-service spring-boot:run
mvn -pl loan-service spring-boot:run
mvn -pl notification-service spring-boot:run
mvn -pl api-gateway spring-boot:run         # start last
```

Create the five databases first (`auth_db`, `product_db`, `customer_db`, `loan_db`,
`notification_db`); each service creates its own tables automatically via Flyway on startup.

### Seed Data

Every service ships a `V2__seed_demo_*.sql` Flyway migration that runs automatically on first
startup, so the platform is explorable immediately without any manual setup:

- **product-service**: two products, `QuickLoan30D` (30-day fixed, lump sum) and
  `InstallmentLoan6M` (6-month fixed, 3 instalments), each with realistic fees configured.
- **customer-service**: two customers, Amara Diallo (individual billing) and Kwame Mensah
  (consolidated billing, anchored to the 25th of the month), each with a fresh credit profile.
- **auth-service**: an `admin` user (`ADMIN` role) and an `amara` user (`CUSTOMER` role, linked
  to the Amara Diallo customer record above). Both passwords are `password123`.
- **notification-service**: templates and enabled rules for every event type, on EMAIL (all
  events) and SMS (payment-due and overdue reminders), plus a risk-band-targeted rule: an
  additional PUSH alert on overdue, only for customers in the `HIGH` risk band.

### Running Tests

```bash
mvn test
```

Runs the full test suite across all seven modules (351 tests). **Docker must be running**: a
handful of these are real integration tests that start Testcontainers-managed Postgres and
RabbitMQ containers, so `mvn test` will fail on those classes if the Docker daemon isn't
reachable. Three kinds of tests make up the suite:

- **Unit tests** (the majority): JUnit 5, Mockito, and AssertJ, no Spring context. Business logic
  that talks to a repository, Feign client, or messaging component is tested with mocked
  collaborators; pure calculation logic (fee formulas, installment scheduling, credit scoring,
  consolidated billing, the loan state machine) is tested directly with no dependencies at all.
- **`@WebMvcTest`/`@WebFluxTest` controller tests**: real Spring MVC/WebFlux dispatch through
  `MockMvc`/`WebTestClient` with a mocked service layer, exercising request mapping, Bean
  Validation, JSON (de)serialization, `GlobalExceptionHandler` wiring, and the `RoleGuard`
  authorization check end to end, one per controller across all seven modules.
- **Testcontainers integration tests** (auth-service, product-service, customer-service,
  loan-service, notification-service): `@SpringBootTest` against a real Postgres (and, where a
  module has a `@RabbitListener`, a real RabbitMQ) container, proving persistence-level behavior
  no mock can, e.g. the self-registration role restriction, the customer idempotency dedupe
  table and loan-service's optimistic-locking conflict (both including a genuine concurrent-request
  race across real threads), consolidated billing day-clamping surviving a real Hibernate
  round-trip, and the sweep job's transaction-rollback-on-failure semantics.

Coverage numbers are in [Test Coverage](#test-coverage) below.

## API Documentation

### Interactive API Docs (Swagger)

Each service exposes its own OpenAPI spec at `/v3/api-docs` and Swagger UI at
`/swagger-ui.html`. The gateway aggregates all of them into a single Swagger UI:

`http://localhost:8080/swagger-ui.html`

Click **Authorize** and paste a JWT (obtained from `/auth/login`, see below) to have it applied
automatically to every subsequent "Try it out" call.

**Pagination**: the four list endpoints with no natural filter (`GET /api/v1/products`,
`GET /api/v1/customers`, `GET /api/v1/notification-rules`, `GET /api/v1/notification-templates`)
return a Spring `Page<T>` (`content`, `totalElements`, `totalPages`, etc.) rather than a raw
array, using standard `page`/`size`/`sort` query parameters (default page size 20).

### Trying It Out

All requests below go through the gateway on port 8080.

```bash
# 1. Log in as the seeded admin
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"password123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 2. List the seeded products
curl -s http://localhost:8080/api/v1/products -H "Authorization: Bearer $TOKEN"

# 3. Disburse a loan against the seeded customer Amara Diallo
curl -s -X POST http://localhost:8080/api/v1/loans -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId":"11111111-1111-1111-1111-111111111111",
    "productId":"33333333-3333-3333-3333-333333333333",
    "principalAmount":2000
  }'

# 4. Record a repayment (use the loan id returned above)
curl -s -X POST http://localhost:8080/api/v1/loans/<loanId>/repayments \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"amount":2050,"reference":"DEMO-REF-1","channel":"MOBILE_MONEY"}'

# 5. Check the customer's credit profile updated
curl -s http://localhost:8080/api/v1/customers/11111111-1111-1111-1111-111111111111/credit-profile \
  -H "Authorization: Bearer $TOKEN"

# 6. Check the notification that fired for the disbursement
curl -s "http://localhost:8080/api/v1/notification-logs?loanId=<loanId>" -H "Authorization: Bearer $TOKEN"

# Manually trigger a sweep job instead of waiting for its nightly schedule
curl -s -X POST http://localhost:8080/api/v1/loans/sweep/overdue -H "Authorization: Bearer $TOKEN"
```

To try the self-service registration flow instead of the seeded users:

```bash
curl -s -X POST http://localhost:8080/auth/register -H "Content-Type: application/json" \
  -d '{"username":"newcustomer","password":"password123"}'
# -> registration always creates a CUSTOMER account (no role field - there's no server-side
# path for a caller to self-elevate to ADMIN); returns a JWT with customerId: null

curl -s -X POST http://localhost:8080/auth/me/complete-profile \
  -H "Authorization: Bearer <token from register>" -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(uuidgen)" \
  -d '{"firstName":"New","lastName":"Customer","email":"new@example.com","phone":"+221700000099","nationalId":"NID999","dateOfBirth":"1995-01-01","address":"Dakar"}'
# -> returns a refreshed JWT with a real customerId. The Idempotency-Key header is optional but
# recommended: this call fans out to customer-service, so retrying with the same key after a
# timeout returns the original customer instead of risking a duplicate.
```

## Architectural Overview

### Technology Stack

| Concern | Choice | Version |
|---|---|---|
| Runtime | Java | 21 |
| Framework | Spring Boot | 3.3.4 |
| Cloud | Spring Cloud | 2023.0.3 |
| Service Discovery | Netflix Eureka | via Spring Cloud |
| API Gateway | Spring Cloud Gateway | via Spring Cloud |
| Inter-service REST | OpenFeign | via Spring Cloud |
| Fault Tolerance | Resilience4j (circuit breaker) | via Spring Cloud |
| Authentication | Spring Security + JWT (jjwt) | via Spring Boot |
| Password Hashing | BCrypt (Spring Security) | via Spring Boot |
| Async Messaging | RabbitMQ + spring-rabbit | 3.x |
| Database | PostgreSQL | 16 |
| ORM | Spring Data JPA + Hibernate | via Boot |
| Schema Migration | Flyway | 10.x |
| DTO Mapping | MapStruct | 1.6.2 |
| Boilerplate | Lombok | 1.18.34 |
| Scheduled Jobs | Quartz (JDBC store) | via Boot |
| API Documentation | springdoc-openapi | 2.6.0 |
| Metrics | Micrometer + Prometheus | via Boot |
| Distributed Tracing | Micrometer Tracing (OTel) + Zipkin | via Boot |
| Structured Logging | logstash-logback-encoder | 7.4 |
| Testing | JUnit 5, Mockito, MockMvc/WebTestClient, Testcontainers | via Boot |
| Coverage | JaCoCo | 0.8.12 |
| Build | Maven (multi-module) | 3.9.x |
| Containerisation | Docker + Docker Compose | n/a |

### Services and Communication

Seven independently deployable services, each owning its own database:

| Service | Port | Responsibility |
|---|---|---|
| `service-registry` | 8761 | Eureka service discovery |
| `api-gateway` | 8080 | Single entry point; validates JWTs, forwards identity headers, routes to services, circuit breakers |
| `auth-service` | 8085 | User registration, login, JWT issuing |
| `product-service` | 8081 | Loan product catalog and fee configuration |
| `customer-service` | 8082 | Customer profiles, loan limits, credit scoring |
| `loan-service` | 8083 | Disbursement, repayment, fee calculation, sweep jobs |
| `notification-service` | 8084 | Event-driven notification templates, rules, and dispatch |

**Only `api-gateway` and `service-registry` are reachable from outside Docker.** Every other
service is internal-only; the gateway is the sole point where JWTs are validated, so nothing
else can reach a service to forge an identity header.

**Authorization** is role-based and enforced downstream, not just at the gateway: each business
service reads the `X-User-Role` header the gateway forwards and rejects a non-`ADMIN` caller
with 403 on operations that are clearly staff/operational actions rather than customer
self-service: product create/update/deactivate, customer status/loan-limit changes, notification
rule/template create/disable/deactivate, and manually triggering a sweep job. A missing
`X-User-Role` header (i.e. a request that somehow bypassed the gateway) gets 400, not 403 or a
silent pass. Deliberately left ungated: `auth`'s register/login/complete-profile (self-service by
definition), all read (`GET`) endpoints, customer self-creation via the registration flow, and
loan-service's core lifecycle operations (disburse/repayment/cancel) - the take-home spec doesn't
clearly establish whether those are customer-initiated or admin-mediated, so gating them one way
risked breaking an intended flow with no clearer signal to go on. This is coarse-grained
role-based access control, not resource-ownership checking: an authenticated `CUSTOMER` can still
fetch any customer's or loan's record by ID, not only their own - a real system would add an
ownership check on top of the role check, which is out of scope here.

Services talk to each other two ways:
- **Synchronous (OpenFeign, Eureka-resolved, Resilience4j circuit breakers):** loan-service
  reads product/customer data before disbursing a loan; auth-service calls customer-service
  once, when a self-registered user completes their profile.
- **Asynchronous (RabbitMQ, `loan.events` topic exchange):** loan-service publishes loan
  lifecycle events; notification-service and customer-service each consume them independently
  to send notifications and keep credit profiles current, respectively.

Key design points, in brief (see inline code comments and Javadoc-style notes for the reasoning
behind each):
- **Loan state machine** enforces legal transitions only (`OPEN` → `OVERDUE` → `WRITTEN_OFF`,
  `OPEN` → `CLOSED`/`CANCELLED`).
- **Installment scheduling** absorbs both date and money rounding remainders into the last
  installment, so flexible tenure and fixed installment counts always combine safely.
- **Sweep jobs** (Quartz, JDBC-backed so schedules survive restarts) retry on failure (15 min
  apart, up to 3 attempts) and are idempotent: fee charges are keyed by
  `(loan, fee type, day)`, so a retried run never double-charges. An hourly self-check job
  detects a sweep that never completed and logs an alert (mocked, no real paging integration).
- **Credit scoring** is a simple deterministic formula (see `CreditProfile` in customer-service)
  recalculated from loan events, not a synchronous call from loan-service.
- **Loan limit changes** are refused if they would increase the limit for a HIGH risk-band
  customer (a decrease is always allowed, since it only reduces exposure), tying the endpoint to
  the credit-scoring engine instead of accepting any value regardless of creditworthiness. Who
  changed a limit and when is captured on every write by JPA auditing on `Customer`
  (`updated_by`/`updated_at`, sourced from the `X-User-Id` header).
- **Customer creation with an Idempotency-Key** runs its insert in an explicit, self-contained
  transaction so a real race between two concurrent requests carrying the same key is caught and
  resolved (the loser rolls back and returns the winner's customer) instead of surfacing a raw
  500, and so a race on email/phone/national ID past the pre-checks surfaces as the same 409 the
  pre-checks themselves return rather than a raw constraint-violation error. The same pattern
  fixes an identical race on a duplicate repayment reference in loan-service.
- **Optimistic locking** (`@Version`) protects `Loan` and `Customer` from a lost update when two
  writers touch the same row concurrently (e.g. a live repayment landing at the same moment as
  the nightly sweep job charging a fee on that loan) - the loser gets a clean 409, not a silently
  overwritten column.
- **Product fee configuration** covers timing and accrual, not just amount: a SERVICE_FEE can be
  charged `AT_DISBURSEMENT` (the default) or `POST_DISBURSEMENT` after a configurable number of
  days (charged by a dedicated nightly sweep job once the trigger date passes); a DAILY_FEE can
  have a grace period before it starts accruing and a cap on the total it can accumulate per loan.
- **Notification rules honor `delayMinutes`/`retryCount`**: a rule with a delay schedules its
  dispatch for later instead of sending immediately; a rule with `retryCount > 1` retries a failed
  dispatch that many times (short fixed pause between attempts) before marking the notification
  FAILED.
- **JWT** is HS256, validated once at the gateway (never re-validated downstream); downstream
  services trust `X-User-Id` / `X-User-Role` / `X-Customer-Id` headers because they're
  unreachable except through the gateway.

### System Diagram

<!-- TODO: architecture diagram image goes here -->

### Observability

- **Structured logs**: every service logs JSON (via `logstash-logback-encoder`) with `traceId`/
  `spanId` fields, ready to ship to any log aggregator.
- **Distributed tracing**: every request gets a trace exported to Zipkin
  (`http://localhost:9411`); Feign calls and RabbitMQ messages propagate trace context across
  service boundaries, so a single loan disbursement shows up as one connected trace.
- **Metrics**: every service exposes `/actuator/prometheus`; Prometheus scrapes all of them
  every 15s (config in `infra/prometheus/prometheus.yml`); Grafana can point at Prometheus as
  a data source to build dashboards.
- **Health**: `/actuator/health` on every service reports database, RabbitMQ (where relevant),
  and, for loan-service, the sweep-job confirmation status.

### Connection and Thread Pools

Every pool below runs on an explicit, named configuration rather than Spring Boot's implicit
defaults, so sizing is visible and tunable via `.env` instead of hidden. All values are safe
local defaults; see `.env.example` for the full list.

| Pool | Services | Settings (env var → default) |
|---|---|---|
| HikariCP (JDBC) | auth, product, customer, loan, notification-service | `DB_POOL_MAX_SIZE` → 10, `DB_POOL_MIN_IDLE` → 5, `DB_POOL_CONNECTION_TIMEOUT` → 30000ms, `DB_POOL_IDLE_TIMEOUT` → 600000ms, `DB_POOL_MAX_LIFETIME` → 1800000ms |
| Tomcat request threads | Same 5 servlet-based services | `SERVER_THREADS_MAX` → 200, `SERVER_THREADS_MIN_SPARE` → 10 |
| RabbitMQ channel pool | customer, loan, notification-service | `RABBITMQ_CHANNEL_POOL_SIZE` → 25 |
| RabbitMQ listener concurrency | customer-service, notification-service (the two consumers; loan-service only publishes) | `RABBITMQ_LISTENER_CONCURRENCY` → 3, `RABBITMQ_LISTENER_MAX_CONCURRENCY` → 10 |
| Quartz scheduler thread pool | loan-service | `QUARTZ_THREAD_POOL_SIZE` → 5 |
| Gateway outbound HTTP client pool | api-gateway | `GATEWAY_HTTP_CLIENT_MAX_CONNECTIONS` → 500, `GATEWAY_HTTP_CLIENT_MAX_IDLE_TIME` → 15s |

Each JDBC-backed service gives its Hikari pool a distinct `pool-name` (e.g.
`auth-service-pool`) so it's identifiable in logs and JMX/metrics rather than the default
anonymous `HikariPool-1`. The gateway is reactive (Netty/WebFlux), so it has no traditional
request-thread pool to size; its equivalent tuning knob is the connection pool used for
outbound calls to downstream services.

### Known Limitations

Scope decisions and simplifications made deliberately, listed here rather than left to be
discovered:

- **SMS and Push notification channels are stubs.** They log the message they would have sent
  instead of calling a real provider (Twilio, Firebase Cloud Messaging, or similar); only EMAIL
  actually sends. Each channel is a `NotificationChannelDispatcher` implementation registered by
  `NotificationChannel`, so wiring in a real SMS/Push provider is a matter of adding a new
  implementation, not changing `NotificationServiceImpl`.
- **Notification targeting covers event type, product, and customer risk band, not a general
  segment or per-customer preference model.** A rule can restrict itself to a product and/or a
  risk band, but there is no concept of an arbitrary customer segment, and no per-customer record
  of which channel a given customer prefers to be reached on.
- **Exception handling, JWT-claim header parsing, and the RBAC role check are duplicated across
  services rather than extracted into a shared library.** Each of the five business services has
  its own near-identical `GlobalExceptionHandler` and its own copy of `RoleGuard`/
  `ForbiddenException`, and the gateway's forwarded-header contract
  (`X-User-Id`/`X-User-Role`/`X-Customer-Id`) is read independently wherever a service needs it.
  This keeps every service independently buildable and deployable with no shared artifact between
  them, at the cost of the same handful of classes being copied five times.
- **Authorization is role-based, not resource-ownership-based**, and a handful of core operations
  (loan disburse/repayment/cancel) are intentionally left ungated. See the authorization paragraph
  under [Services and Communication](#services-and-communication) for the exact scope and why.
- **The system diagram is a placeholder.** See [System Diagram](#system-diagram); no generated
  image is included.

### Test Coverage

Coverage is measured with [JaCoCo](https://www.jacoco.org/jacoco/) (`jacoco-maven-plugin`,
wired into the root `pom.xml`), instrumented automatically on every `mvn test` run. Each
module gets its own report at `<module>/target/site/jacoco/index.html`.

The ratio excludes categories with no testable logic: generated MapStruct mapper
implementations, plain DTO records, `@Configuration` bean-wiring classes, and each service's
`*Application` bootstrap class, so the number reflects actual business-logic coverage rather
than being diluted by boilerplate. Everything else (controllers, exception handlers, security,
Feign fallback factories, Quartz sweep jobs) counts against the ratio, including classes with
awkward-to-test infrastructure dependencies.

| Module | Line coverage |
|---|---|
| api-gateway | 100.0% |
| notification-service | 100.0% |
| auth-service | 95.8% |
| customer-service | 94.5% |
| loan-service | 92.9% |
| product-service | 87.2% |
| service-registry | n/a: its only class is the excluded `@EnableEurekaServer` bootstrap class; covered instead by a context-load smoke test |
| **Combined** | **93.9%** (1212/1291 measurable lines) |

### Project Layout

```
lending-platform/
├── service-registry/       Eureka server
├── api-gateway/             Single entry point, JWT validation, routing
├── auth-service/            Registration, login, JWT issuing
├── product-service/         Loan product catalog and fees
├── customer-service/        Customers, loan limits, credit scoring
├── loan-service/            Core loan engine and sweep jobs
├── notification-service/    Templates, rules, and channel dispatch
├── infra/
│   ├── postgres-init/       Creates the 5 databases on first Postgres startup
│   └── prometheus/          Prometheus scrape config
└── docker-compose.yml
```

Each service follows the same internal layout: `domain` (JPA entities and enums),
`repository`, `service` (business logic), `dto`, `mapper` (MapStruct), `api` (REST
controllers), and `exception` (a `@RestControllerAdvice`-based error handler). Design
rationale for the less obvious decisions is documented as a short comment at the point of the
decision (state machine, fee formulas, sweep-job retry/idempotency, JWT header forwarding,
etc.) rather than in a separate document, so it stays next to the code it explains.
