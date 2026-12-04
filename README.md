# DeliveryLog V2 — Advanced Delivery Partner & Operations Platform

DeliveryLog V2 is a full-stack multi-platform delivery partner management, real-time SSE order dispatch, attendance & adherence tracking, analytics/CSV reporting, and 4-stage complaint resolution platform built with **React 18 + Vite 6**, **Spring Boot 3.5.12 (Java 21)**, **Flyway (`V1`–`V6`)**, **Docker**, and **TiDB Cloud Starter**.

## Live Production URLs (Baseline V1 `e56e229`)

- **Frontend (GitHub Pages):** https://kirthik9224.github.io/Deliverylogs-partner/
- **Backend API (Render):** https://deliverylog-backend.onrender.com/api
- **Backend Health:** https://deliverylog-backend.onrender.com/actuator/health

---

## Core V2 Capabilities

- **Admin Operations Console (`/admin`, `ROLE_ADMIN`):** 7-tab command center (**Overview**, **Orders & Dispatch** with `PESSIMISTIC_WRITE` atomic assignment, **Complaints** 4-stage escalation, **Support Tickets**, **Partners** search + account suspend/activate + single-use reset tokens, **Fleet Shifts** roster scheduler/canceller, and **Fleet Analytics + Audit Trail**).
- **Real-Time Operations & Idempotent Reminders:** Short-lived single-use SSE stream tickets (`POST /api/events/ticket` -> `GET /api/events/stream?ticket=...`) with automatic 30s fallback sync plus scheduled 30-minute upcoming shift reminder runner (`@Scheduled`).
- **Partner Operations & Mobile Resilience:** Daily attendance check-in/check-out & 30-day adherence grading (`partner_attendance`), unified operational timeline (`/activity`), global offline/retry connectivity banner (`AppLayout`), and magic-byte PNG/JPEG validation enforced on both profile avatars and delivery completion proofs.
- **Multi-Period Analytics & CSV Reports:** `DAILY` / `WEEKLY` / `MONTHLY` performance metrics (`completionRatePct`, `onTimeRatePct`, `cancellationRatePct`, `averageDeliveryMinutes`, platform breakdown) and formula-safe CSV exports across Earnings, Order History, Wallet Ledger, and Admin Operations.
- **Security & Token Hardening (`V5` + `V6`):** Strong-password validation, `jti` JWTs, SHA-256 hashed refresh-token rotation/revocation, 15-min single-use reset tokens, IP sliding-window auth rate limiting, `X-Request-Id` MDC correlation, and immutable `admin_audit_logs`.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React 18, Vite 6, React Router 6, Lucide Icons, Leaflet, Vitest + Testing Library |
| Backend | Java 21, Spring Boot 3.5.12, Maven Wrapper (`./mvnw`), Spring Security + JJWT, Spring Data JPA, Springdoc OpenAPI |
| Database | TiDB Cloud Starter (Prod), MySQL 8 (Dev), H2 MySQL-mode (Local/Test), Flyway `V1`–`V6` (26 tables) |
| Deployment | Docker multi-stage build (Render), GitHub Pages, GitHub Actions CI/CD |

---

## Local Quickstart

### 1. Backend (H2 In-Memory Profile)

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
