# Form & Field — E-Commerce Backend

A modular e-commerce backend built with **Java 21, Spring Boot, PostgreSQL, and Redis**, focusing on data consistency, concurrency safety, fault tolerance, security, and clean software architecture.

The project implements real-world backend engineering patterns, including Domain-Driven Design (DDD), atomic inventory management, Cache-Aside, API idempotency, Transactional Outbox, and Saga-style compensating transactions.

## Tech Stack

| Category | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.4 |
| Database | PostgreSQL 16, Spring Data JPA, Hibernate |
| Caching | Redis 7, Spring Cache |
| Migrations | Flyway |
| Security | Spring Security, JWT, BCrypt |
| Resilience | Resilience4j |
| Observability | Spring Boot Actuator, Micrometer, SLF4J MDC |
| DevOps | Docker, Docker Compose, Maven |

## Architecture

The application follows a **modular monolith architecture** inspired by Domain-Driven Design, with business functionality organized into modules with clearly defined responsibilities.

```text
src/main/java/com/example/shop_app/
├── catalog/       # Product catalog, lifecycle, and caching
├── inventory/     # Stock reservations and audited adjustments
├── order/         # Checkout, order lifecycle, and expiration
├── payment/       # Payment processing and monitoring
├── users/         # Authentication and account management
├── admin/         # Dashboard and business statistics
└── common/        # Shared infrastructure
    ├── config/
    ├── domain/
    ├── filter/
    ├── metrics/
    ├── outbox/
    ├── security/
    └── service/
```

Each business module separates API endpoints, application services, domain models, and infrastructure concerns.

## Key Features

### Product Catalog & Redis Caching

- Product browsing with pagination, search, filtering, and sorting.
- Administrative product creation, editing, and lifecycle management.
- Product lifecycle: `DRAFT`, `PUBLISHED`, and `ARCHIVED`.
- Cache-Aside pattern using Spring Cache and Redis.
- Configurable cache TTL and Jackson JSON serialization.
- Transaction-aware cache invalidation following successful database commits.

### Inventory Management & Concurrency

Prevents overselling through atomic conditional database updates and transactional stock management.

- Atomic stock reservation, commitment, and release.
- Database constraints preventing negative quantities and duplicate inventory records.
- Automatic stock restoration following payment declines, order cancellation, or reservation expiration.
- Administrative stock adjustments using pessimistic locking.
- Persistent audit history recording the administrator, adjustment quantity, reason, and resulting stock.
- Idempotent inventory adjustments to prevent duplicate mutations.

### Checkout & Order Management

- Registered customer and guest checkout.
- Server-side customer identification and price calculation.
- Shipping address snapshots stored using PostgreSQL JSONB.
- Customer order history and authorized order details.
- Idempotent order cancellation with atomic inventory release.
- Scheduled expiration of abandoned pending orders.
- Administrative order listing, search, filtering, and detail retrieval.

Payment, cancellation, and expiration operations coordinate through pessimistic order locking to prevent conflicting state transitions.

### API Idempotency

Checkout, payment processing, and administrative inventory adjustments use the `Idempotency-Key` header with persistent PostgreSQL uniqueness constraints.

- Prevents duplicate business operations across requests and application restarts.
- Replays previously completed operations without repeating their side effects.
- Rejects conflicting key reuse with `409 Conflict`.
- Coordinates concurrent requests through database constraints, transactions, and locking.

Redis remains dedicated to catalog caching rather than serving as the source of truth for idempotency.

### Payment Processing & Fault Tolerance

Implements Saga-style compensating operations to maintain consistency between orders, payments, and inventory.

| Scenario | Behavior |
|---|---|
| Successful payment | Mark order as paid and commit reserved stock |
| Confirmed decline | Cancel order and release reserved stock |
| Gateway failure | Roll back local payment processing and preserve the pending reservation |
| Reservation expiration | Cancel abandoned pending orders and restore stock |
| Payment replay | Return the existing result without repeating stock mutations |

Resilience4j provides circuit breaker protection around the simulated payment gateway.

Supported simulation methods:

- `CARD` — Successful payment.
- `FAIL_CARD` — Confirmed payment decline.
- `TIMEOUT` — Gateway timeout.

### Authentication & Security

- Stateless JWT authentication using Spring Security.
- BCrypt password hashing.
- Role-based access control with `CUSTOMER` and `ADMIN` roles.
- Signed, order-bound guest checkout tokens.
- Ownership verification for order retrieval, cancellation, payment, and payment replay.
- Customer profile editing and password management.
- Token-version-based JWT invalidation following password changes.
- Environment-based configuration for sensitive credentials.

### Administration & Reporting

Dedicated administrative endpoints provide:

- Product and inventory management.
- Paginated order and payment monitoring.
- Order details and payment summaries.
- Product counts grouped by lifecycle status.
- Low-stock and sold-out inventory statistics.
- Order counts grouped by status.
- Paid revenue aggregated by currency.

Order and payment administration are read-only, preserving business-controlled state transitions.

### Transactional Outbox

Business events are persisted alongside their corresponding business operations within the same database transaction.

A scheduled outbox processor handles pending events asynchronously, providing a foundation for reliable event-driven integration without requiring a message broker in the current implementation.

### Observability

- Request correlation using `X-Correlation-Id` and SLF4J MDC.
- Custom business metrics through Micrometer.
- Application health monitoring using Spring Boot Actuator.
- Structured logging for critical business operations.

## Getting Started

### Prerequisites

- Java 21
- Docker and Docker Compose
- Git

### 1. Clone the repository

```bash
git clone https://github.com/AyoubGourstane04/shop-app-backend.git
cd shop-app-backend
```

### 2. Configure environment variables

Copy the provided `.env.example` file.

**Linux / macOS**

```bash
cp .env.example .env
```

**Windows PowerShell**

```powershell
Copy-Item .env.example .env
```

Configure the required database credentials, Redis settings, JWT signing secret, guest checkout signing secret, and other application settings using the variable names defined in `.env.example`.

Ensure the environment variables are loaded by your application startup mechanism.

> **Security:** Never commit `.env` or real credentials to version control. Only `.env.example`, containing safe placeholder values, should be tracked.

### 3. Start infrastructure

```bash
docker compose up -d
```

This starts the configured PostgreSQL and Redis services.

### 4. Run the application

**Linux / macOS**

```bash
./mvnw spring-boot:run
```

**Windows PowerShell**

```powershell
.\mvnw.cmd spring-boot:run
```

Flyway automatically applies pending database migrations during startup, including the core schema, catalog seed data, transactional outbox, checkout identities, reservation expiration, inventory adjustment history, and authentication token versioning.

**Default API URL:** `http://localhost:8080`

### 5. Build and verify

**Linux / macOS**

```bash
./mvnw clean verify
```

**Windows PowerShell**

```powershell
.\mvnw.cmd clean verify
```

The packaged application is generated in the `target/` directory.

## API Overview

All business endpoints use the `/api/v1` prefix.

### Authentication & Accounts

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a customer |
| POST | `/auth/login` | Authenticate and obtain a JWT |
| GET | `/users/me` | Retrieve authenticated profile |
| PATCH | `/users/me` | Update profile information |
| POST | `/users/me/password` | Change password and invalidate previous JWTs |

### Catalog & Inventory

| Method | Endpoint | Description |
|---|---|---|
| GET | `/products` | Browse published products |
| GET | `/products/{id}` | Retrieve product details |
| GET | `/inventory/{productId}` | Retrieve product stock |
| POST | `/inventory/batch-check` | Check stock for multiple products |

### Orders & Payments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/orders/checkout` | Create a customer or guest order |
| GET | `/orders/my-orders` | Retrieve customer order history |
| GET | `/orders/{id}` | Retrieve authorized order details |
| POST | `/orders/{id}/cancel` | Cancel an eligible pending order |
| POST | `/payments/{orderId}` | Process a simulated payment |

### Administration

All administrative operations require the `ADMIN` role.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/products` | Create a draft product |
| GET | `/admin/products` | List all products |
| GET | `/admin/products/{id}` | Retrieve product details |
| PUT | `/admin/products/{id}` | Update product information |
| PATCH | `/admin/products/{id}/status` | Change product lifecycle status |
| POST | `/inventory/{productId}/initialize` | Initialize product inventory |
| POST | `/admin/inventory/{productId}/adjust` | Perform an audited stock adjustment |
| GET | `/admin/orders` | List and filter orders |
| GET | `/admin/orders/{id}` | Retrieve complete order details |
| GET | `/admin/payments` | List payment records |
| GET | `/admin/payments/{id}` | Retrieve payment details |
| GET | `/admin/dashboard` | Retrieve business statistics |

### Request Headers

| Header | Purpose |
|---|---|
| `Authorization: Bearer <token>` | Authenticated customer and administrative operations |
| `Idempotency-Key` | Checkout, payments, and inventory adjustments |
| `X-Guest-Checkout-Token` | Authorized guest order operations |
| `X-Correlation-Id` | Request correlation and tracing |

When retrying an idempotent operation, reuse the original key and matching request payload.

Application health is available at `/actuator/health`.

## Order Processing Flow

```mermaid
flowchart TD
    A[Checkout] --> B[Reserve Inventory]
    B --> C[Pending Order]

    C --> D[Process Payment]
    C --> E[Cancel or Expire Order]

    D --> F{Payment Result}

    F -->|Success| G[Commit Reserved Stock]
    G --> H[PAID]

    F -->|Declined| I[Release Reserved Stock]
    I --> J[CANCELLED]

    F -->|Gateway Failure| K[Roll Back Payment]
    K --> C

    E --> L[Release Reserved Stock]
    L --> J
```

## Design Patterns & Engineering Principles

| Pattern / Principle | Application |
|---|---|
| Domain-Driven Design | Business-oriented modules and clear responsibilities |
| Modular Monolith | Unified deployment with modular internal architecture |
| Cache-Aside | Redis-backed product caching |
| Transactional Outbox | Atomic persistence of business operations and events |
| Saga-style Compensation | Payment failure and inventory restoration workflows |
| Idempotency | Safe retries and duplicate operation prevention |
| Circuit Breaker | Payment gateway fault tolerance |
| Optimistic & Pessimistic Locking | Concurrent entity updates and state transitions |
| ACID Transactions | Database-level business consistency |
| Audit Trail | Persistent administrative inventory adjustment history |

## Project Status

The core e-commerce functionality, administrative APIs, and customer account features are implemented.

Live integration testing has covered checkout, successful and declined payments, idempotent replay, authorization, inventory management, order cancellation, dashboard statistics, and administrative operations.

The project is currently undergoing final security verification, reservation expiration testing, and deployment preparation.

> **Payment disclaimer:** The payment gateway is simulated for educational and demonstration purposes. Public payment processing remains gated pending final release verification. Real payment integration would require provider-side idempotency, secure payment handling, and reconciliation mechanisms.

## License

This project is licensed under the [MIT License](LICENSE).
