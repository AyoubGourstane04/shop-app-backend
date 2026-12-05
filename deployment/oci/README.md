# Form & Field — Cloud Deployment Guide

This document describes the deployment of Form & Field on Oracle Cloud Infrastructure (OCI), using Docker Compose, Nginx and Cloudflare.

## 1. Infrastructure Specifications

| Resource | Configuration |
|---|---|
| Cloud provider | Oracle Cloud Infrastructure |
| Operating system | Ubuntu Server 24.04 LTS |
| CPU architecture | ARM64 / aarch64 |
| CPU | 2 cores |
| RAM | Approximately 12 GB |
| Storage | 45 GB |
| Application domain | formandfield.dpdns.org |
| Image CDN domain | images.formandfield.dpdns.org |
| DNS provider | Cloudflare |
| Domain registrar | DigitalPlat |

The deployment shares an existing cloud VM with other applications. Resource limits, dedicated networks and alternative ports prevent conflicts with existing services.

## 2. Deployment Architecture

```text
Internet
    |
    | HTTPS :443
    v
Cloudflare Edge
    |
    | Origin Rule: 443 → 8443
    | Full (strict) TLS
    v
OCI Virtual Machine
    |
    +-- Nginx HTTPS Reverse Proxy (:8443)
            |
            v
        React + Nginx (127.0.0.1:8086)
            |
            v
        Spring Boot API (:8080)
            |
            +-- PostgreSQL (:5432)
            +-- Redis (:6379)
            +-- Cloudflare R2 (HTTPS)
```

Product images are delivered through a dedicated CDN hostname connected directly to Cloudflare R2.

## 3. Prerequisites

- SSH access to an OCI Linux instance.
- Docker Engine and Docker Compose.
- Git.
- An active Cloudflare DNS zone.
- A Cloudflare R2 bucket and scoped API credentials.
- Available host ports 8086 and 8443.
- Permission to configure the necessary network ingress.

## 4. Repository Setup

```bash
mkdir -p ~/FormandField
cd ~/FormandField

git clone https://github.com/AyoubGourstane04/shop-app-backend.git
git clone https://github.com/AyoubGourstane04/shop-app-frontend.git
```

## 5. Environment Configuration

From the backend repository:

```bash
cd ~/FormandField/shop-app-backend
umask 077
cp .env.example .env
chmod 600 .env
```

Configure database credentials, authentication secrets and R2 credentials using `.env.example` as a reference.

Deployment-specific settings:

```dotenv
DB_HOST=postgres
DB_PORT=5432
REDIS_HOST=redis
REDIS_PORT=6379

FRONTEND_PORT=8086
CORS_ALLOWED_ORIGINS=http://localhost:8086,https://formandfield.dpdns.org
FORWARD_HEADERS_STRATEGY=framework

VITE_LOCAL_PAYMENT_ENABLED=true

R2_BUCKET_NAME=form-field-product-images
R2_PUBLIC_URL=https://images.formandfield.dpdns.org
```

Generate independent, strong database passwords and authentication secrets.

Never commit the populated `.env` file.

## 6. Container Deployment

Validate the Compose configuration:

```bash
docker compose -f compose.full.yaml config --quiet
```

Build the application images sequentially to reduce peak resource consumption:

```bash
docker compose -f compose.full.yaml build backend
docker compose -f compose.full.yaml build frontend
```

Start the services:

```bash
docker compose -f compose.full.yaml up -d
```

Verify their status:

```bash
docker compose -f compose.full.yaml ps
```

### Container Resource Limits

| Service | Memory limit | CPU limit |
|---|---:|---:|
| Spring Boot | 1536 MiB | 1.0 |
| PostgreSQL | 768 MiB | 0.75 |
| Redis | 256 MiB | 0.25 |
| Frontend Nginx | 128 MiB | 0.25 |
| HTTPS reverse proxy | 128 MiB | 0.25 |

The backend JVM heap is limited using `-XX:MaxRAMPercentage=60.0`.

These limits constrain running containers, not image builds.

### Network Isolation

Two Docker networks separate application communication from data services:

- `frontend-network`: frontend and backend communication.
- `data-network`: private backend, PostgreSQL and Redis communication.

PostgreSQL and Redis use persistent Docker volumes. Neither database service is published on the host.

The frontend is bound exclusively to `127.0.0.1:8086`.

## 7. HTTPS Reverse Proxy

The dedicated HTTPS reverse proxy runs as a separate Nginx container using host networking.

Prepare the runtime directories:

```bash
cd ~/FormandField

mkdir -p reverse-proxy ssl
chmod 700 ssl

cp shop-app-backend/deployment/oci/reverse-proxy/* reverse-proxy/
```

Generate a Cloudflare Origin CA certificate through the Cloudflare dashboard.

Store the certificate and private key in:

```text
~/FormandField/ssl/origin.pem
~/FormandField/ssl/origin.key
```

Protect the private key:

```bash
chmod 600 ~/FormandField/ssl/origin.key
```

The reverse proxy listens on port 8443 and forwards requests to the application on port 8086.

Before starting it, verify that its Cloudflare IP allowlist matches the current official IPv4 ranges published at https://www.cloudflare.com/ips/.

Start the reverse proxy:

```bash
cd ~/FormandField/reverse-proxy

docker compose config --quiet
docker compose up -d
docker compose exec nginx nginx -t
```

Test the origin locally:

```bash
curl -kI \
  --resolve formandfield.dpdns.org:8443:127.0.0.1 \
  https://formandfield.dpdns.org:8443
```

The `-k` option is used only for local diagnosis because Cloudflare Origin CA certificates are not publicly trusted browser certificates.

## 8. Cloudflare DNS and Port Mapping

Configure the application's domain with Cloudflare nameservers.

Create a proxied DNS A record pointing to the OCI public IP address.

### Origin Rule

| Setting | Value |
|---|---|
| Hostname | formandfield.dpdns.org |
| Destination port override | 8443 |

Matching expression:

```text
(http.host eq "formandfield.dpdns.org")
```

### TLS Configuration

- SSL/TLS encryption mode: Full (strict).
- Always Use HTTPS: Enabled.
- Universal SSL: Active.
- Origin authentication: Cloudflare Origin CA certificate.

The destination port override allows the public application to use standard HTTPS while avoiding conflicts with existing services occupying ports 80 and 443 on the VM.

Inbound access to port 8443 should be restricted to Cloudflare IP ranges. The dedicated Nginx proxy implements an application-level IP allowlist.

## 9. Cloudflare R2 and CDN

Product images are stored in the `form-field-product-images` R2 bucket.

The Spring Boot application uploads validated images using the S3-compatible API.

Configure the following custom domain in the R2 bucket settings:

```text
images.formandfield.dpdns.org
```

Create a Cloudflare Cache Rule matching this hostname.

| Setting | Value |
|---|---|
| Cache eligibility | Eligible for cache |
| Edge TTL | Respect Cache-Control; bypass if absent |
| Browser TTL | Respect origin TTL |

Uploaded images use unique object keys and the following cache header:

```http
Cache-Control: public, max-age=31536000, immutable
```

Verify CDN caching by requesting an uploaded image repeatedly:

```bash
curl -sS -D - -o /dev/null "IMAGE_URL"
```

A `cf-cache-status: HIT` response confirms that the image is served from Cloudflare's edge cache.

## 10. Deployment Verification

Check application availability:

```bash
curl -I https://formandfield.dpdns.org
```

Inspect container health and resource consumption:

```bash
docker compose -f compose.full.yaml ps
docker compose -f compose.full.yaml stats --no-stream
```

Inspect backend logs:

```bash
docker compose -f compose.full.yaml logs --tail=100 backend
```

Functional validation covers authentication, authorization, product management, inventory, guest and authenticated checkout, simulated payments, image uploads and CDN caching.

## 11. Security Considerations

- JWT authentication and role-based authorization.
- Order ownership verification.
- Checkout and payment idempotency.
- Controlled forwarded HTTP headers.
- Full (strict) TLS encryption.
- Cloudflare origin IP allowlisting.
- Private database and cache networks.
- Scoped R2 credentials.
- Non-root Spring Boot runtime container.
- Sensitive environment files and certificates excluded from Git.

Payments are simulated. Real payment card information must not be entered.

## 12. Maintenance and Shutdown

Stop only the Form & Field application:

```bash
cd ~/FormandField/shop-app-backend
docker compose -f compose.full.yaml down
```

Stop the dedicated HTTPS reverse proxy:

```bash
cd ~/FormandField/reverse-proxy
docker compose down
```

Persistent volumes are preserved by default.

Disable the application's public DNS record when the temporary deployment is no longer needed.

Do not use global Docker pruning commands on a shared VM.

Origin CA certificates must be replaced before expiration. Cloudflare IP allowlists must also be kept current.

## 13. Deployment Scope

This infrastructure demonstrates a cloud-hosted, containerized three-tier web application with secure public access, managed object storage and CDN acceleration.

It is an academic demonstration deployed on a single cloud VM, rather than a highly available, multi-instance production environment.