# DeliveryLog – Automated Testing & Verification Guide

## 1. Backend Test Suite (JUnit 5 + Spring Boot MockMvc + H2)

Runs against an in-memory H2 database configured in MySQL compatibility mode with Flyway migrations `V1`–`V5`.

### Command
```powershell
cd backend
.\mvnw.cmd clean test -B
```

### Coverage Breakdown (`7` Test Classes / `18` Tests)
1. `DeliveryLogIntegrationTest` (`3` tests): Partner auth/registration/dashboard/accept/advance/deliver order flow; order rejection reason flow; 4-stage complaint workflow enforcing `ADMIN` RBAC on `/analyze` and blocking spoofed `senderRole` / unauthorized penalty waivers.
2. `ProfileAndPhoneIntegrationTest` (`3` tests): 10-digit Indian mobile validation (`^[6-9]\d{9}$`), vehicle profile updates, and magic-byte/size validation + binary upload/replace/delete for `partner_profile_photos`.
3. `SecurityAndModuleFeaturesIntegrationTest` (`4` tests):
   - Admin RBAC isolation (`403` for `PARTNER`, `200` for `ADMIN`) & support ticket lifecycle (`OPEN -> RESOLVED -> CLOSED`, preventing reopen).
   - Concurrent wallet withdrawal safety via `ExecutorService` thread pool verifying zero negative balance/double-withdrawal under `PESSIMISTIC_WRITE`.
   - Strong password rejection (`400`), refresh token rotation & `/logout` revocation (`401`), `/admin/users/{id}/reset-token` + `/auth/reset-password` full login cycle, and auth rate-limiter `429` enforcement.
   - Searchable order history (`?q=`), earnings CSV export with formula escaping, shift schedule `409 Conflict` overlap protection & cancellation, `X-Request-Id` / CSP headers, and `/v3/api-docs` OpenAPI `200`.
4. `V2OperationsIntegrationTest` (`3` tests): Admin overview, atomic order dispatch, partner suspend/reactivate (with instant JWT + refresh revocation), shift roster, fleet analytics/CSV, audit logs; attendance check-in/out + `409` duplicate check, activity feed, order/wallet CSVs & filtered notifications; proof magic-byte `400` check, single-use SSE ticket replay `401`, and idempotent `@Scheduled` shift reminder test.
5. `OrderStateMachineTest` (`2` tests): Valid and invalid order transition enforcement.
6. `EarningsServiceTest` (`1` test): Range calculations and salary impact logic.
7. `InputValidationUtilTest` (`2` tests): Phone normalization and strong password checks.

---

## 2. Frontend Test Suite & Build (Vitest + Testing Library + Vite)

### Commands
```powershell
cd frontend
npm test
npm run build
```

### Coverage (`src/test/App.test.jsx` — `12` Tests)
- Public landing page (`/`) CTA & navigation
- Validation utilities (`isValidPhoneNumber`, `normalizePhoneInput`, `validatePasswordStrength`)
- Profile page avatar upload/replace/remove triggers & invalid-phone inline feedback
- `PaginationBar` page range & navigation callbacks
- `ComplaintsPage` RBAC rendering guard hiding admin escalation controls from `PARTNER` accounts
- `AdminPage` `Partners` tab reset-token issuance & suspend controls for `ADMIN` role
- `ShiftsPage` Daily Attendance `Check In Today` action
- `AppLayout` Offline Connection Banner & Retry trigger on `offline` event

---

## 3. Container Build Check
```powershell
cd backend
docker build -t deliverylog-backend-check .
```
