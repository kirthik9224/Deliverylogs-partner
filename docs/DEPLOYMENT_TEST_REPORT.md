# DeliveryLog – Deployment & Verification Test Report

## 1. Environment & Network Readiness
- **TiDB Cloud Host Reachability (`gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000`):** Verified TCP port `4000` reachable (`TIDB_TCP_4000=True`).
- **TiDB Cloud TLS/SSL Verification:** Verified `openssl s_client -starttls mysql` against `gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000` (`subject=CN=*.ap-southeast-1.prod.aws.tidbcloud.com`, `issuer=C=US, O=Let's Encrypt, CN=YE2`, `Verify return code: 0 (ok)`).
- **Hibernate TiDB Support:** Confirmed `org.hibernate.dialect.TiDBDialect` present in `hibernate-core-6.6.44.Final.jar` and configured in `application-prod.yml`.
- **TiDB SQL Authentication:** Not executed yet because `DB_PASSWORD` is not set in the local environment or `.env` (must be supplied securely in Render or locally).

## 2. Maven & Backend Tests
- Command: `.\mvnw.cmd test -B -o`
- Result: **6/6 passed** (`DeliveryLogIntegrationTest`: 3, `EarningsServiceTest`: 1, `OrderStateMachineTest`: 2).
- Validated Flyway migrations `V1__init_schema.sql`, `V2__seed_demo_data.sql`, and `V3__complaints_reviews_wallet.sql` with Hibernate `ddl-auto: validate`.

## 3. Docker Build & Container Runtime Verification
- Image built: `docker build -t deliverylog-backend:verify .` (`maven:3.9.9-eclipse-temurin-21` -> `eclipse-temurin:21-jre`) — **Succeeded** (`34.9s` package inside Docker).
- Container runtime probe (`PORT=10000`, `SPRING_PROFILES_ACTIVE=h2`, `CORS_ALLOWED_ORIGINS=https://kirthik9224.github.io,http://localhost:5173`):
  - `/actuator/health` → `UP`
  - CORS `Access-Control-Allow-Origin` → `https://kirthik9224.github.io`
  - `POST /api/auth/register` → `201 Created` (`DOCKER_REGISTER_OK=True`)
  - `POST /api/auth/login` → JWT issued (`Arjun Sharma`)
  - `GET /api/dashboard/summary` → `200 OK` (`DL-IND-1042`)
  - `GET /api/orders/history` → `200 OK` (`4` records)
  - `GET /api/complaints` → `200 OK` (`2` records)
  - `GET /api/earnings/summary` → `200 OK` (`355.00`)
  - `GET /api/wallet` → `200 OK` (`1895.00`)
  - Container logs checked: `LOGS_EXPOSE_SECRET=False` (no JWT secret or passwords printed).

## 4. Frontend Production Build & Live GitHub Pages
- Command: `npm run build` (`vite build`) — **Succeeded** (`1677` modules transformed in `3.58s`).
- GitHub Pages URL (`https://kirthik9224.github.io/Deliverylogs-partner/`): Verified HTTP `200` and live rendering of Splash, Welcome, Login, and Register screens.
- Remaining live wiring: Deploy `deliverylog-backend` on Render with TiDB `DB_PASSWORD`, then set `VITE_API_BASE_URL` in GitHub Actions Variables and re-run `deploy-pages.yml`.
