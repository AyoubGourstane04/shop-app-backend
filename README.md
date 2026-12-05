# Form & Field — E-Commerce Backend

A full-featured e-commerce REST API built with Spring Boot and Java 21, designed around a modular monolith architecture with transactional consistency, secure authentication, inventory management and cloud-native deployment.

**Live application:** [formandfield.dpdns.org](https://formandfield.dpdns.org)  
**Frontend repository:** [shop-app-frontend](https://github.com/AyoubGourstane04/shop-app-frontend)

## Features

- JWT authentication and role-based access control.
- Product catalog, categories and inventory management.
- Authenticated and guest checkout.
- Idempotent order creation and payment processing.
- Simulated payment gateway with compensating transactions.
- Automatic expiration of unpaid orders and inventory reservations.
- Redis caching and Flyway database migrations.
- Administration endpoints for products, inventory, orders and payments.
- Cloudflare R2 image storage with CDN delivery.

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.4 |
| Security | Spring Security, JWT |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL 16 |
| Database migrations | Flyway |
| Caching | Redis 7 |
| Resilience | Resilience4j |
| Object storage | Cloudflare R2, AWS SDK for Java |
| Containerization | Docker, Docker Compose |
| Reverse proxy | Nginx |
| Cloud infrastructure | Oracle Cloud Infrastructure (OCI) |
| DNS, TLS and CDN | Cloudflare |
| Build tool | Maven |

## Software Architecture

The backend follows a modular monolith architecture, separating business responsibilities into distinct domains:

- **Catalog:** Product and category management.
- **Inventory:** Stock availability, reservations and adjustments.
- **Order:** Checkout, order lifecycle and reservation expiration.
- **Payment:** Idempotent payment processing and compensation.
- **User:** Authentication, authorization and account management.
- **Admin:** Administrative operations and reporting.
- **Common:** Shared infrastructure, security, metrics and object storage.

### Design Principles

- Transactional consistency and compensating operations.
- Idempotency for checkout and payment requests.
- Optimistic and pessimistic locking for concurrent operations.
- Transactional outbox pattern.
- Cache eviction following product modifications.
- Circuit breaker protection for simulated payment gateway failures.

## Cloud Architecture

```text
Internet Users
      |
   HTTPS :443
      |
Cloudflare DNS / TLS / Origin Rules
      |
   HTTPS :8443
      |
Oracle Cloud Infrastructure (ARM64)
      |
Nginx HTTPS Reverse Proxy
      |
React + Nginx (127.0.0.1:8086)
      |
Spring Boot REST API (:8080)
      |
      +---- PostgreSQL
      |
      +---- Redis
      |
      +---- Cloudflare R2
```

Product images uploaded to R2 are delivered through a dedicated Cloudflare CDN domain:

`https://images.formandfield.dpdns.org`

The application is deployed using isolated Docker networks, persistent volumes and container resource limits. PostgreSQL, Redis and Spring Boot are not directly exposed to the internet.

Public HTTPS traffic is routed through Cloudflare using a destination port override and Full (strict) TLS encryption.

## Getting Started

### Prerequisites

- Java 21
- Maven
- Docker and Docker Compose
- Cloudflare R2 credentials

### Clone the Repository

```bash
git clone https://github.com/AyoubGourstane04/shop-app-backend.git
cd shop-app-backend
```

### Environment Configuration

Create a `.env` file using `.env.example` as a reference.

Configure the required values for:

- PostgreSQL connection
- Redis connection
- JWT and guest checkout secrets
- CORS allowed origins
- Cloudflare R2 credentials and public URL

Sensitive configuration files are excluded from version control.

### Local Backend Development

Start the infrastructure services:

```bash
docker compose up -d
```

Run the application:

```bash
./mvnw spring-boot:run
```

The backend is available at:

`http://localhost:8080`

### Full-Stack Docker Deployment

Clone the frontend repository alongside the backend:

```text
FormAndField/
├── shop-app-backend/
└── shop-app-frontend/
```

From the backend directory:

```bash
docker compose -f compose.full.yaml up -d --build
```

Check the running services:

```bash
docker compose -f compose.full.yaml ps
```

View backend logs:

```bash
docker compose -f compose.full.yaml logs -f backend
```

The frontend is available at `http://localhost:8081` by default. The host port can be configured using `FRONTEND_PORT`.

## Cloud Deployment

The application has been deployed on an Ubuntu ARM64 instance hosted on Oracle Cloud Infrastructure.

The deployment includes:

- Container resource limits.
- Isolated application and data networks.
- Dedicated Nginx HTTPS reverse proxy.
- Cloudflare Origin CA certificate.
- Cloudflare DNS and destination port mapping.
- Origin access restrictions.
- Cloudflare R2 object storage and verified CDN caching.

Reference reverse proxy configurations are available in `deployment/oci/reverse-proxy/`.

## Testing

Run the automated backend tests:

```bash
./mvnw test
```

The deployed application has also undergone functional and security validation covering authentication, authorization, checkout, payment replay protection, inventory consistency, HTTPS connectivity and CDN caching.

## Project Scope

Developed as an academic engineering project combining full-stack software development, distributed system design principles and cloud computing infrastructure.

Payment processing is simulated and does not involve real financial transactions.

## Author

**Ayoub Gourstane**

[GitHub](https://github.com/AyoubGourstane04)