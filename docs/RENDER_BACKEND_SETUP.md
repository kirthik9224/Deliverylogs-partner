# DeliveryLog – Render Backend Deployment Setup

## Blueprint vs Manual Web Service
- **Blueprint (`render.yaml`):** Reads `render.yaml` from the repository root (`https://github.com/kirthik9224/Deliverylogs-partner`), pre-fills `name: deliverylog-backend`, `runtime: docker`, `region: singapore`, `rootDir: backend`, `dockerfilePath: ./Dockerfile`, `healthCheckPath: /actuator/health`, `autoDeploy: true`, and generates `JWT_SECRET` automatically. You only enter `DB_PASSWORD` during setup.
- **Manual Web Service:** Requires manually typing every build setting (`Environment: Docker`, `Region: Singapore`, `Root Directory: backend`, `Dockerfile Path: ./Dockerfile`, `Health Check Path: /actuator/health`) and manually adding all 8 environment variables.
- **Recommended Method:** **Render Blueprint** (`https://render.com/deploy?repo=https://github.com/kirthik9224/Deliverylogs-partner`) because `render.yaml` is already configured and kept in sync with `application-prod.yml`.

---

## Render Service Settings
- **Repository:** `kirthik9224/Deliverylogs-partner`
- **Branch:** `main`
- **Service Name:** `deliverylog-backend`
- **Region:** Singapore
- **Environment / Runtime:** Docker
- **Root Directory:** `backend`
- **Dockerfile Path:** `./Dockerfile`
- **Health Check Path:** `/actuator/health`
- **Port Binding:** Spring Boot binds `server.port: ${PORT:${SERVER_PORT:8080}}`, automatically listening on Render's assigned `PORT`.

---

## Manual Steps in Render Dashboard
1. Open https://render.com/deploy?repo=https://github.com/kirthik9224/Deliverylogs-partner (or **Dashboard → New + → Blueprint** and choose `kirthik9224/Deliverylogs-partner`).
2. When prompted for `DB_PASSWORD`, paste your TiDB Cloud password for user `439H9R5SxeuMnx2.root`.
3. Click **Apply** / **Create Web Service**.
4. Wait for the Docker build and health check (`/actuator/health`) to turn green.
5. Copy your live Render URL (e.g., `https://deliverylog-backend.onrender.com`).
