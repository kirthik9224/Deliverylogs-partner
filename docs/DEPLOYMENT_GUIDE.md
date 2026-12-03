# DeliveryLog – Production Deployment Guide (TiDB Cloud + Render + GitHub Pages)

## Architecture
- **Frontend:** React 18 + Vite SPA deployed to **GitHub Pages** (`https://kirthik9224.github.io/Deliverylogs-partner/`) via [.github/workflows/deploy-pages.yml](file:///C:/Users/kirth/.gemini/antigravity/scratch/deliverylog/.github/workflows/deploy-pages.yml).
- **Backend:** Java 21 / Spring Boot 3.5.12 Docker Web Service deployed to **Render** (`deliverylog-backend`, Singapore region) via [render.yaml](file:///C:/Users/kirth/.gemini/antigravity/scratch/deliverylog/render.yaml) and [Dockerfile](file:///C:/Users/kirth/.gemini/antigravity/scratch/deliverylog/backend/Dockerfile).
- **Database:** **TiDB Cloud Starter** (MySQL-compatible, Singapore `ap-southeast-1`, port `4000`, TLS `VERIFY_IDENTITY`) with automated Flyway schema migrations (`V1`, `V2`, `V3`).

---

## Step-by-Step Deployment Sequence

1. **Verify TiDB Cloud Database (`deliverylog`):**
   See [TIDB_DATABASE_SETUP.md](TIDB_DATABASE_SETUP.md).
2. **Deploy Backend on Render:**
   See [RENDER_BACKEND_SETUP.md](RENDER_BACKEND_SETUP.md) and enter the secrets listed in [PRODUCTION_ENV_VARIABLES.md](PRODUCTION_ENV_VARIABLES.md).
3. **Verify Render Health & CORS:**
   Confirm `GET https://<your-render-service>.onrender.com/actuator/health` returns `{"status":"UP"}`.
4. **Connect GitHub Pages Frontend:**
   - Set GitHub Actions repository variable `VITE_API_BASE_URL` = `https://<your-render-service>.onrender.com/api` under **Settings → Secrets and variables → Actions → Variables**.
   - Re-run **Deploy Frontend to GitHub Pages** in GitHub **Actions**.
5. **Verify Live Flows:**
   Open `https://kirthik9224.github.io/Deliverylogs-partner/`, register or log in (`arjun.sharma@deliverylog.demo` / `Demo@123`), and verify Dashboard, Orders, History, Complaints, Earnings, and Wallet.
