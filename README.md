# DeliveryLog — Delivery Partner Operations, Earnings & Complaint Platform

DeliveryLog is a full-stack multi-platform delivery partner management, live order tracking, earnings/wallet ledger, shift scheduling, and 4-stage complaint resolution platform built with **React 18 + Vite 6**, **Spring Boot 3.5.12 (Java 21)**, **Flyway (`V1`–`V5`)**, **Docker**, and **TiDB Cloud Starter**.

## Live Production URLs

- **Frontend (GitHub Pages):** https://kirthik9224.github.io/Deliverylogs-partner/
- **Backend API (Render):** https://deliverylog-backend.onrender.com/api
- **Backend Health:** https://deliverylog-backend.onrender.com/actuator/health

---

## Core Architecture & Features

- **Partner Onboarding & Auth Hardening (`V5`):** Strong-password enforcement (8+ chars, upper/lower/digit), JWT Bearer tokens with unique `jti` identifiers, SHA-256 hashed refresh-token rotation & revocation (`POST /api/auth/logout`), single-use 15-minute password reset tokens (`POST /api/auth/reset-password`), and IP-based sliding-window auth rate limiting.
- **Role-Based Access Control (`PARTNER` & `ADMIN`):** Partner routes scoped strictly to the authenticated partner; Staff Operations Admin Console (`/admin` -> `/api/admin/**`) guarded by `@PreAuthorize("hasRole('ADMIN')")` for complaint analysis/escalation, penalty waivers, support ticket lifecycle transitions, and partner password-reset token issuance.
- **Order Lifecycle State Machine & Live Tracking:** Enforced `ASSIGNED -> ACCEPTED -> NAVIGATING_TO_PICKUP -> ARRIVED_AT_PICKUP -> PICKUP_CONFIRMED -> IN_TRANSIT -> ARRIVED_AT_DROPOFF -> DELIVERED` (or `REJECTED` / `CANCELLED`), batch query loading (eliminating N+1 queries), completion proof storage, and Demo/Device GPS route tracking via OpenStreetMap / Leaflet.
- **Financial Integrity, Earnings & Wallet:** Pessimistic row-level database locking (`PESSIMISTIC_WRITE`) on wallet debits/credits, paginated searchable transaction ledger (`/api/wallet/transactions?q=&from=&to=`), CSV earnings statement export (`/api/earnings/export`) with spreadsheet formula neutralization, and issue-aware salary simulation.
- **Shift Scheduling & Support Help Desk:** Overlap-protected shift scheduling (`409 Conflict` detection) with cancellation (`PATCH /api/shifts/{id}/cancel`), 53 standardized complaint problems across 10 categories, and structured support ticket resolution lifecycle.
- **Durable Partner Profile Photos (`V4`):** Magic-byte validated PNG/JPEG photo uploads (up to 2 MB) stored in TiDB/MySQL `MEDIUMBLOB` (`partner_profile_photos`) alongside 10-digit Indian mobile validation (`^[6-9]\d{9}$`).
- **Observability & OpenAPI:** `X-Request-Id` MDC correlation filter, strict `CSP` / `X-Frame-Options: DENY` / `Referrer-Policy` headers, and interactive OpenAPI docs at `/swagger-ui.html` (`/v3/api-docs`).

---

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React 18, Vite 6, React Router 6, Lucide Icons, Leaflet, Vitest + Testing Library |
| Backend | Java 21, Spring Boot 3.5.12, Maven Wrapper (`./mvnw`), Spring Security + JJWT, Spring Data JPA, Springdoc OpenAPI |
| Database | TiDB Cloud Starter (Prod), MySQL 8 (Dev), H2 MySQL-mode (Local/Test), Flyway `V1`–`V5` (23 tables) |
| Deployment | Docker multi-stage build (Render), GitHub Pages, GitHub Actions CI/CD |

---

## Local Quickstart

### 1. Backend (H2 In-Memory Profile — Zero External DB Required)

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Backend runs at `http://localhost:8080` (`http://localhost:8080/actuator/health`, `http://localhost:8080/swagger-ui.html`).

### 2. Frontend (Vite Dev Server)

```powershell
cd frontend
npm install
npm test
npm run dev
```

Frontend runs at `http://localhost:5173`.

### 3. Seeded Demo Accounts (Local H2 & Demo Seeder)

| Role | Email | Mobile | Password |
|---|---|---|---|
| Partner | `arjun.sharma@deliverylog.demo` | `9876543210` | `Demo@123` |
| Admin | `admin@deliverylog.demo` | `9876500001` | `Admin@123` |

---

## Project Structure & Docs

- `backend/` — Spring Boot 3 REST API, Flyway migrations (`V1`–`V5`), Dockerfile, and JUnit 5 integration/unit suite.
- `frontend/` — React 18 SPA across 18 routed pages (including `/admin`), shared pagination/layout components, and Vitest suite.
- `docs/`
  - [API Documentation](docs/API_DOCUMENTATION.md)
  - [Database Design & ER Diagram](docs/DATABASE_ER_DIAGRAM.md)
  - [Security Architecture](docs/SECURITY_ARCHITECTURE.md)
  - [Testing Guide](docs/TESTING_GUIDE.md)
  - [Deployment Guide](docs/DEPLOYMENT_GUIDE.md)
  - [Release Notes](docs/RELEASE_NOTES.md)
