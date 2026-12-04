# DeliveryLog – Production Deployment Guide (TiDB Cloud + Render + GitHub Pages)

## Architecture
- **Frontend:** React 18 + Vite 6 SPA deployed to **GitHub Pages** (`https://kirthik9224.github.io/Deliverylogs-partner/`) via [.github/workflows/deploy-pages.yml](../.github/workflows/deploy-pages.yml).
- **Backend:** Java 21 / Spring Boot 3.5.12 Docker Web Service deployed to **Render** (`deliverylog-backend`, Singapore region) via [render.yaml](../render.yaml) and [Dockerfile](../backend/Dockerfile).
- **Database:** **TiDB Cloud Starter** (MySQL-compatible, Singapore `ap-southeast-1`, port `4000`, TLS `VERIFY_IDENTITY`) with automated Flyway schema migrations (`V1`–`V5`).

---

## Step-by-Step Deployment Sequence

1. **Verify TiDB Cloud Database (`deliverylog`):**
   See [TIDB_DATABASE_SETUP.md](TIDB_DATABASE_SETUP.md). Ensure additive migrations `V1`–`V5` have not been modified after prior checksum verification.
2. **Deploy Backend on Render:**
   See [RENDER_BACKEND_SETUP.md](RENDER_BACKEND_SETUP.md) and confirm the variables listed in [PRODUCTION_ENV_VARIABLES.md](PRODUCTION_ENV_VARIABLES.md) (including optional `AUTH_RATE_LIMIT_PER_MINUTE=60`).
3. **Verify Render Health, Headers & OpenAPI:**
   - `GET https://<your-render-service>.onrender.com/actuator/health` returns `200` `{"status":"UP"}`.
   - Response headers include `X-Request-Id`, `X-Frame-Options: DENY`, `Referrer-Policy`, and `Content-Security-Policy`.
   - `GET https://<your-render-service>.onrender.com/v3/api-docs` returns valid OpenAPI JSON (`200`).
4. **Connect & Deploy GitHub Pages Frontend:**
   - Confirm GitHub Actions repository variable `VITE_API_BASE_URL` = `https://<your-render-service>.onrender.com/api` under **Settings → Secrets and variables → Actions → Variables**.
   - Push to `main` or manually trigger **Deploy Frontend to GitHub Pages** in GitHub **Actions**.
5. **Post-Deploy End-to-End Smoke Verification:**
   - Open `https://kirthik9224.github.io/Deliverylogs-partner/` and confirm zero console errors and zero failed CORS requests.
   - Sign in as partner (`arjun.sharma@deliverylog.demo` / `Demo@123`) and verify Dashboard analytics, searchable Order History, CSV Earnings Export, Wallet search/withdrawal, Shift scheduling, Profile photo upload, and server-side Logout.
   - Sign in as admin (`admin@deliverylog.demo` / `Admin@123`) and verify `/admin` Admin Operations Console access, while verifying standard partner accounts receive `403 Forbidden` on `/api/admin/**`.
