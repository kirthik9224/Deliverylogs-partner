# DeliveryLog – TiDB Cloud Starter Database Setup

## Instance Summary
- **Instance:** `deliverylog-db` (TiDB Cloud Starter – MySQL Compatible)
- **Region:** Singapore (`ap-southeast-1`)
- **Host:** `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`
- **Port:** `4000`
- **Database:** `deliverylog`
- **Username:** `439H9R5SxeuMnx2.root`
- **Password:** Stored securely via `DB_PASSWORD` environment variable (never committed to Git).

---

## Spring Boot & HikariCP Configuration
Configured in `backend/src/main/resources/application-prod.yml`:
- **JDBC Driver:** `com.mysql.cj.jdbc.Driver`
- **JDBC URL:**
  `jdbc:mysql://${DB_HOST:gateway01.ap-southeast-1.prod.aws.tidbcloud.com}:${DB_PORT:4000}/${DB_NAME:deliverylog}?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&useServerPrepStmts=true&cachePrepStmts=true&serverTimezone=UTC`
- **TLS Verification:** Verified via `openssl s_client -starttls mysql` against `gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000` (`Let's Encrypt` cert chain, `Verify return code: 0 (ok)`), compatible with Java 21's default `cacerts`.
- **Hibernate Dialect:** `org.hibernate.dialect.TiDBDialect` with `spring.jpa.hibernate.ddl-auto: validate`.
- **HikariCP Pool Settings (Serverless-safe):**
  - `maximum-pool-size: 8`
  - `minimum-idle: 2`
  - `connection-timeout: 30000`
  - `idle-timeout: 180000`
  - `max-lifetime: 300000`
  - `keepalive-time: 60000`
  - `connection-test-query: SELECT 1`

---

## Schema Migration & Data Safety
- **Migration Tool:** Flyway (`classpath:db/migration`) with `baseline-on-migrate: true`.
- **Migrations Applied Automatically on Boot:**
  1. `V1__init_schema.sql`: 14 core tables (`users`, `delivery_partners`, `rejection_reasons`, `orders`, `order_assignments`, `order_status_history`, `delivery_locations`, `platform_accounts`, `shifts`, `payouts`, `earnings`, `notifications`, `delivery_proofs`, `support_tickets`).
  2. `V2__seed_demo_data.sql`: 6 standardized order rejection reasons.
  3. `V3__complaints_reviews_wallet.sql`: Timing columns on `orders`, `problem_catalog` (53 problems across 10 categories), `order_reviews`, `complaints`, `complaint_messages`, `wallet_accounts`, and `wallet_transactions`.
- `DemoDataSeeder` only inserts demo accounts/orders when `users` count is `0`, preserving all existing production records across restarts.
