# DeliveryLog – Delivery Partner Management & Order Tracking Platform

DeliveryLog is a full-stack delivery partner management and order tracking platform built with **React + Vite**, **Java 21 / Spring Boot 3.5**, **Spring Security + JWT**, **Flyway**, and **MySQL 8**.

---

## Key Capabilities

- **15 Responsive Screens:** Splash, Welcome, Login (email/mobile, show/hide password, remember me, forgot password), Registration, Home Dashboard, Order Assignment (Accept / Reject with reason), Live Order Tracking (8-state machine + Demo GPS / Device Geolocation), Delivery Completion (proof upload & confirmation code + Earnings confirmation), Account Linking (Zomato, Swiggy, Amazon demo adapters), Profile, My Shifts, Support & FAQs, My Earnings (charts, payouts, range filters), Delivery History, and Notifications.
- **State-Driven Order Lifecycle:** Strictly enforces `ASSIGNED -> ACCEPTED -> NAVIGATING_TO_PICKUP -> ARRIVED_AT_PICKUP -> PICKUP_CONFIRMED -> IN_TRANSIT -> ARRIVED_AT_DROPOFF -> DELIVERED` (plus `REJECTED` / `CANCELLED`), rejecting invalid jumps with HTTP 400.
- **Normalized 14-Table MySQL Schema:** Managed by Flyway (`V1__init_schema.sql`, `V2__seed_demo_data.sql`) with JPA entities, foreign keys, unique constraints, indexes, and automatic initial demo dataset (`DemoDataSeeder`).
- **Mobile-First & Desktop Adaptive UI:** Desktop left sidebar + top header; mobile bottom navigation + slide-over menu using brand palette (`#45749B`, `#8FACC3`, `#FFFFFF`, `#F5F8FA`, `#222222`, `#DCE3E8`).

---

## Project Structure

```text
deliverylog/
├── backend/                  # Spring Boot 3.5 REST API, Security, JPA, Flyway, Tests
│   ├── src/main/java/com/deliverylog/
│   ├── src/main/resources/
│   │   ├── db/migration/     # Flyway V1 schema & V2 seed data
│   │   ├── application.yml
│   │   ├── application-dev.yml
│   │   ├── application-prod.yml
│   │   └── application-h2.yml
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                 # React 18 + Vite SPA
│   ├── src/
│   │   ├── components/       # Navbar, Sidebar, BottomNavigation, Cards, MapTracker, Loading
│   │   ├── context/          # AuthContext
│   │   ├── layouts/          # AppLayout (responsive shell)
│   │   ├── pages/            # All 15 screens
│   │   ├── routes/           # ProtectedRoute
│   │   ├── services/         # Axios + JWT refresh interceptors
│   │   └── styles/           # Brand CSS tokens & global styles
│   ├── e2e/                  # Playwright E2E spec
│   ├── netlify.toml
│   └── public/_redirects
├── docs/
│   ├── DATABASE_ER_DIAGRAM.md
│   ├── API_DOCUMENTATION.md
│   └── DEPLOYMENT_GUIDE.md
├── .env.example
├── render.yaml
└── DEVELOPMENT_PROGRESS.md
```

---

## Local Installation & Running

### 1. Environment Setup
Copy `.env.example` to `.env` and fill in your local MySQL 8 password and a random 32+ character `JWT_SECRET`.

### 2. Backend (Spring Boot + MySQL 8)
```powershell
cd backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-25.0.2"
$env:DB_PASSWORD="your_mysql_password"
.\mvnw.cmd spring-boot:run
```
> For an instant zero-config local preview using H2 in MySQL compatibility mode without MySQL credentials:
> `.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2`

### 3. Frontend (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

### Demo Credentials (Seeded on Empty Database)
- **Email / Mobile:** `arjun.sharma@deliverylog.demo` or `+919876543210`
- **Password:** `Demo@123`

---

## Testing & Production Builds

- **Backend Unit & Integration Tests (JUnit 5 + Mockito + MockMvc):**
  ```powershell
  cd backend
  .\mvnw.cmd test -B
  ```
- **Frontend Unit Tests (Vitest + Testing Library):**
  ```powershell
  cd frontend
  npm test
  ```
- **Playwright E2E Tests (requires running frontend & backend):**
  ```powershell
  cd frontend
  npx playwright install chromium
  npm run test:e2e
  ```
- **Production Builds:**
  - Frontend: `cd frontend && npm run build` (`frontend/dist`)
  - Backend: `cd backend && .\mvnw.cmd package -DskipTests` (`backend/target/deliverylog-backend-1.0.0.jar`)

---

## Documentation Index
- [Database ER Diagram](docs/DATABASE_ER_DIAGRAM.md)
- [API & State Machine Documentation](docs/API_DOCUMENTATION.md)
- [Deployment & Operations Guide](docs/DEPLOYMENT_GUIDE.md)
- [TiDB Cloud Database Setup](docs/TIDB_DATABASE_SETUP.md)
- [Render Backend Setup](docs/RENDER_BACKEND_SETUP.md)
- [Production Environment Variables](docs/PRODUCTION_ENV_VARIABLES.md)
- [Deployment Test Report](docs/DEPLOYMENT_TEST_REPORT.md)
- [Development Progress Log](DEVELOPMENT_PROGRESS.md)
