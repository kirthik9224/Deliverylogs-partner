# DeliveryLog – Production Deployment & Operations Guide

## 1. Architecture Overview
- **Frontend:** React 18 + Vite SPA (`frontend/dist`), deployed to **Netlify** or **Vercel** with SPA fallback (`frontend/public/_redirects` and `frontend/netlify.toml`).
- **Backend:** Spring Boot 3.5 JAR (`backend/target/deliverylog-backend-1.0.0.jar`), containerized via `backend/Dockerfile` and configured for **Render** (`render.yaml`).
- **Database:** Managed **MySQL 8** instance with automated **Flyway** schema migrations (`V1__init_schema.sql`, `V2__seed_demo_data.sql`).

---

## 2. Database Setup (Managed MySQL 8)
1. Provision a MySQL 8 database named `deliverylog` (e.g., AWS RDS, PlanetScale/Aiven/Railway MySQL 8, or DigitalOcean Managed MySQL).
2. Create a dedicated application DB user with `SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES` privileges on `deliverylog.*`.
3. Enable automated daily snapshots and binary logging for point-in-time recovery.
4. On backend startup, Flyway automatically executes schema migrations in `classpath:db/migration`.

---

## 3. Backend Deployment (Render)
1. Push repository to GitHub (ensure `.env` is excluded by `.gitignore`).
2. Create a Render Web Service pointing to `render.yaml` (or Docker root `backend/Dockerfile`).
3. Set required environment variables in the Render dashboard:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_HOST`, `DB_PORT=3306`, `DB_NAME=deliverylog`, `DB_USERNAME`, `DB_PASSWORD`
   - `JWT_SECRET` (minimum 32-byte cryptographically random string)
   - `CORS_ALLOWED_ORIGINS=https://your-deliverylog-site.netlify.app`
   - Optional live platform keys: `PLATFORM_INTEGRATION_MODE=live`, `ZOMATO_API_KEY`, `SWIGGY_API_KEY`, `AMAZON_API_KEY` (leave `PLATFORM_INTEGRATION_MODE=demo` until official partner credentials are granted).
4. Verify `/actuator/health` returns `{"status":"UP"}`.

---

## 4. Frontend Deployment (Netlify / Vercel)
1. Connect GitHub repository to Netlify (base directory: `frontend`, build command: `npm run build`, publish directory: `dist`).
2. Configure environment variable in Netlify:
   - `VITE_API_BASE_URL=https://your-deliverylog-backend.onrender.com/api`
   - `VITE_MAP_PROVIDER=openstreetmap`
   - `VITE_GPS_MODE=demo`
3. SPA routing is automatically handled by `frontend/netlify.toml` and `frontend/public/_redirects`.
4. Confirm HTTPS, login flow, dashboard load, and API requests in browser DevTools.

---

## 5. Known Limitations & Future Improvements
- **Third-Party Delivery Platforms:** Zomato, Swiggy, and Amazon connections currently use Demo Adapters (`PlatformAdapter` implementations). Enabling live order ingestion requires official partner API agreements and webhook verification secrets.
- **Live GPS & Turn-by-Turn Navigation:** Uses clearly labelled Demo GPS Mode plus browser `navigator.geolocation` coordinates and OpenStreetMap links; production fleet routing can plug in Google Maps Directions API or Mapbox SDK.
- **Password Reset Delivery:** `/api/auth/forgot-password` logs reset requests without exposing user existence; connect an SMTP/SMS provider (e.g., SendGrid/Twilio) and reset-token table for live email/OTP delivery.
- **Cloud Object Storage for Delivery Proofs:** Proofs are currently persisted as base64 data URLs in `delivery_proofs`; migrate to S3/GCS presigned uploads for high-volume photo storage.
