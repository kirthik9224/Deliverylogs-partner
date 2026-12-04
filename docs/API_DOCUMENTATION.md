# DeliveryLog – REST API & Workflow Documentation

- **Local Base URL:** `http://localhost:8080/api`
- **Production Base URL:** `https://deliverylog-backend.onrender.com/api`
- **OpenAPI JSON / Swagger UI:** `/v3/api-docs` and `/swagger-ui.html`
- **Request Correlation:** Every response includes `X-Request-Id` (propagated or generated per request).

All endpoints except `/api/auth/**`, `/actuator/health`, `/actuator/info`, `/v3/api-docs/**`, and `/swagger-ui/**` require `Authorization: Bearer <accessToken>`. Staff endpoints under `/api/admin/**` additionally require `ROLE_ADMIN`.

---

## Authentication Workflow
1. **Register (`POST /api/auth/register`)** or **Login (`POST /api/auth/login`)** returns `accessToken`, `refreshToken` (persisted as SHA-256 hash in `refresh_tokens`), `expiresInMs`, and `user` profile.
2. Passwords require at least 8 characters with uppercase, lowercase, and a digit, and are hashed with **BCrypt** (`BCryptPasswordEncoder`).
3. **`POST /api/auth/refresh`** rotates the refresh session (revoking the consumed token and issuing a fresh JWT pair with unique `jti`).
4. **`POST /api/auth/logout`** revokes the supplied refresh token server-side.
5. **`POST /api/auth/forgot-password`** issues a single-use 15-minute SHA-256 hashed reset token silently (no account enumeration); **`POST /api/auth/reset-password`** applies a new strong password and revokes active refresh sessions.
6. All `POST` endpoints under `/api/auth/**` are protected by a sliding-window IP rate limiter (`app.security.auth-rate-limit-per-minute`, returning `429 Too Many Requests` when exceeded).

---

## Order Lifecycle State Machine

```text
ASSIGNED ──▶ ACCEPTED ──▶ NAVIGATING_TO_PICKUP ──▶ ARRIVED_AT_PICKUP ──▶ PICKUP_CONFIRMED ──▶ IN_TRANSIT ──▶ ARRIVED_AT_DROPOFF ──▶ DELIVERED
   │            │                    │                    │                   │                 │
   ▼            ▼                    ▼                    ▼                   ▼                 ▼
REJECTED    CANCELLED            CANCELLED            CANCELLED           CANCELLED         CANCELLED
```

Invalid transitions return **HTTP 400 Bad Request**.

---

## API Endpoints

### Authentication (`/api/auth`)
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create partner user, vehicle profile & platform placeholders |
| POST | `/api/auth/login` | Authenticate via email or 10-digit mobile + password |
| POST | `/api/auth/refresh` | Rotate refresh token for new JWT pair |
| POST | `/api/auth/logout` | Revoke active refresh token server-side |
| POST | `/api/auth/forgot-password` | Request non-enumerating password reset token |
| POST | `/api/auth/reset-password` | Reset password using single-use reset token & revoke sessions |

### Dashboard & Orders
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/dashboard/summary` | Partner profile, KPI counts, performance analytics (`completionRatePct`, `onTimeRatePct`, `cancellationRatePct`, `averageDeliveryMinutes`), unread alerts, active & incoming orders |
| GET | `/api/orders/assignments` | List pending `ASSIGNED` orders |
| GET | `/api/orders/active` | List orders in active delivery lifecycle |
| GET | `/api/orders/history?status=ALL&q=&page=0&size=10` | Paginated & searchable `DELIVERED`, `REJECTED`, and `CANCELLED` history |
| GET | `/api/orders/rejection-reasons` | List active rejection reason options |
| GET | `/api/orders/{id}` | Detailed order info, status history & completion proof |
| POST | `/api/orders/{id}/accept` | Accept assignment (`ASSIGNED` -> `ACCEPTED`) |
| POST | `/api/orders/{id}/reject` | Reject assignment with reason ID (`ASSIGNED` -> `REJECTED`) |
| PATCH | `/api/orders/{id}/status` | Advance valid status; on `DELIVERED`, stores proof & atomically credits earnings |

### Tracking & Platform Accounts
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/tracking/{orderId}` | Current coordinates, route history, remaining distance, ETA |
| POST | `/api/tracking/{orderId}/location` | Record Demo or Device GPS coordinate point |
| GET | `/api/accounts` | List Zomato, Swiggy, and Amazon connection status |
| POST | `/api/accounts/connect` | Connect platform via configured adapter |
| DELETE | `/api/accounts/{id}` | Disconnect platform account |

### Profile & Avatar Photo
| Method | Endpoint | Description |
|---|---|---|
| GET / PUT | `/api/profile` | View or update partner profile (10-digit phone) & vehicle details |
| PATCH | `/api/profile/availability` | Toggle `ONLINE` / `OFFLINE` availability |
| POST | `/api/profile/photo` | Upload/replace PNG or JPEG profile photo (max 2 MB, magic-byte validated) |
| GET | `/api/profile/photo` | Fetch authenticated partner's stored profile photo |
| GET | `/api/profile/photo/{partnerId}` | Fetch profile photo for specified partner (owner or admin) |
| DELETE | `/api/profile/photo` | Remove partner profile photo |

### Shifts, Earnings, Payouts & Wallet
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/shifts` | List scheduled, active, completed, and cancelled shifts |
| POST | `/api/shifts/schedule` | Schedule future shift (`409 Conflict` on overlapping slots) |
| POST | `/api/shifts/start` | Start scheduled or on-demand shift |
| POST | `/api/shifts/end` | End active shift and compute working minutes |
| PATCH | `/api/shifts/{id}/cancel` | Cancel an upcoming `SCHEDULED` shift |
| GET | `/api/earnings/summary?range=WEEK` | Today/Week/Month totals, incentives, bonuses & 7-day chart |
| GET | `/api/earnings/history?range=MONTH&page=0&size=10` | Paginated per-order earnings breakdown |
| GET | `/api/earnings/export?range=MONTH` | Download CSV statement (formula-injection sanitized) |
| GET | `/api/payouts` | Weekly payout records and settlement status |
| GET | `/api/wallet` | Wallet balances & issue-aware salary breakdown |
| GET | `/api/wallet/transactions?q=&from=&to=&page=0&size=10` | Searchable, date-filtered paginated wallet ledger |
| POST | `/api/wallet/withdraw` | Pessimistically locked withdrawal to UPI/Bank |
| POST | `/api/wallet/calculate-salary` | Issue-based salary calculator simulation |

### Complaints, Reviews, Notifications & Support
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/complaints/problems` | List all 53 standardized problems across 10 categories |
| GET | `/api/complaints?stage=ALL&category=ALL` | List authenticated partner's complaints |
| POST | `/api/complaints/customer-raise` | Stage 1: Customer raises complaint on delivered order |
| POST | `/api/complaints/{id}/analyze` | Stage 2 (`ROLE_ADMIN` required): Company operations analyzes complaint |
| POST | `/api/complaints/{id}/escalate` | Stage 3 (`ROLE_ADMIN` required): Authority escalates to partner |
| POST | `/api/complaints/{id}/messages` | Stage 4: Chat/Call log (`senderRole` derived server-side from JWT role) |
| POST | `/api/complaints/{id}/resolve` | Resolve escalated ticket (penalty waiver restricted to `ROLE_ADMIN`) |
| GET / POST | `/api/reviews` / `/api/reviews/order/{orderId}` | View or submit customer ratings & comments |
| GET / PATCH | `/api/notifications` | Paginated alerts + mark single or all read |
| GET / POST | `/api/support/tickets` | List or create support tickets |
| GET | `/api/support/faqs` | Fetch Help Centre FAQs |

### Staff Admin Operations (`/api/admin`, Requires `ROLE_ADMIN`)
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/complaints?stage=ALL&category=ALL` | List all partner complaints system-wide |
| POST | `/api/admin/complaints/{id}/analyze` | Advance complaint to `COMPANY_ANALYZING` |
| POST | `/api/admin/complaints/{id}/escalate` | Escalate complaint to `ESCALATED_TO_PARTNER` |
| POST | `/api/admin/complaints/{id}/resolve` | Admin resolve with optional penalty waiver |
| GET | `/api/admin/support/tickets` | List all partner support tickets |
| PATCH | `/api/admin/support/tickets/{id}` | Transition ticket status (`OPEN`/`IN_PROGRESS`/`RESOLVED`/`CLOSED`) |
| GET | `/api/admin/partners` | List registered partner profiles |
| POST | `/api/admin/users/{userId}/reset-token` | Generate single-use 15-min password reset token for a user |
| GET | `/api/admin/overview` | Fleet status counts, pending/active orders, escalations & today's earnings |
| GET / POST | `/api/admin/orders` | Search/paginate fleet orders or create operational order |
| POST | `/api/admin/orders/{id}/assign` | Atomically dispatch/reassign order to partner (`PESSIMISTIC_WRITE`) |
| GET | `/api/admin/partners/search?q=&page=&size=` | Search & paginate partners with account active status |
| PATCH | `/api/admin/partners/{partnerId}/status` | Activate or suspend partner account (immediately revokes sessions) |
| GET / POST | `/api/admin/shifts` | Fleet shift roster list or schedule shift for partner |
| PATCH | `/api/admin/shifts/{id}/cancel` | Cancel scheduled shift |
| GET | `/api/admin/analytics?period=WEEKLY` | Fleet-wide `DAILY`/`WEEKLY`/`MONTHLY` analytics |
| GET | `/api/admin/reports/operations.csv` | Formula-safe fleet operations CSV report |
| GET | `/api/admin/audit-logs?page=&size=` | Paginated immutable administrative audit trail |

### V2 Partner Operations, Attendance, Analytics & SSE Events
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/attendance?from=&to=&page=&size=` | Paginated attendance log & 30-day adherence summary |
| POST | `/api/attendance/check-in` | Record daily check-in (`ON_TIME`/`LATE`, prevents duplicate `409`) |
| POST | `/api/attendance/check-out` | Record daily check-out & compute worked minutes |
| GET | `/api/analytics/performance?period=WEEKLY` | `DAILY`/`WEEKLY`/`MONTHLY` metrics & platform breakdown |
| GET | `/api/activity?page=&size=` | Unified partner operational activity timeline |
| GET | `/api/orders/history/export` | Formula-safe Order History CSV download |
| GET | `/api/wallet/transactions/export` | Formula-safe Wallet Ledger CSV download |
| POST / GET | `/api/events/ticket` / `/api/events/stream?ticket=` | Single-use 60s ticket exchange + Server-Sent Events (`SseEmitter`) |
