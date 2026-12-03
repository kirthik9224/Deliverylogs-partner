# DeliveryLog – REST API & Workflow Documentation

Base URL (Local): `http://localhost:8080/api`

All endpoints except `/api/auth/**` and `/actuator/health` require `Authorization: Bearer <accessToken>`.

---

## Authentication Workflow
1. **Register (`POST /api/auth/register`)** or **Login (`POST /api/auth/login`)** returns `accessToken`, `refreshToken`, `expiresInMs`, and `user` profile.
2. Passwords are hashed with **BCrypt** (`BCryptPasswordEncoder`) and never returned in responses.
3. Frontend attaches `Authorization: Bearer <accessToken>` on every request and transparently refreshes expired access tokens via **`POST /api/auth/refresh`**.
4. **`POST /api/auth/forgot-password`** accepts email or mobile number and returns a generic non-enumerating confirmation message.

---

## Order Lifecycle State Machine

```text
ASSIGNED ──▶ ACCEPTED ──▶ NAVIGATING_TO_PICKUP ──▶ ARRIVED_AT_PICKUP ──▶ PICKUP_CONFIRMED ──▶ IN_TRANSIT ──▶ ARRIVED_AT_DROPOFF ──▶ DELIVERED
   │            │                    │                    │                   │                 │
   ▼            ▼                    ▼                    ▼                   ▼                 ▼
REJECTED    CANCELLED            CANCELLED            CANCELLED           CANCELLED         CANCELLED
```

Invalid transitions (such as skipping from `ASSIGNED` directly to `DELIVERED`, or modifying `DELIVERED` / `REJECTED`) return **HTTP 400 Bad Request**.

---

## API Endpoints

### Authentication
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create partner user, vehicle profile & platform placeholders |
| POST | `/api/auth/login` | Authenticate via email or mobile + password |
| POST | `/api/auth/refresh` | Exchange refresh token for new JWT pair |
| POST | `/api/auth/forgot-password` | Queue password reset instructions |

### Dashboard
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/dashboard/summary` | Partner profile, KPI counts, today/weekly earnings, unread alerts, active & incoming orders |

### Orders & Lifecycle
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/orders/assignments` | List pending `ASSIGNED` orders |
| GET | `/api/orders/active` | List orders currently in active delivery lifecycle |
| GET | `/api/orders/history?status=ALL&page=0&size=10` | Paginated `DELIVERED`, `REJECTED`, and `CANCELLED` orders |
| GET | `/api/orders/rejection-reasons` | List active rejection reason options |
| GET | `/api/orders/{id}` | Detailed order information, status history, and proof |
| POST | `/api/orders/{id}/accept` | Accept assignment (`ASSIGNED` -> `ACCEPTED`) |
| POST | `/api/orders/{id}/reject` | Reject assignment with reason ID (`ASSIGNED` -> `REJECTED`) |
| PATCH | `/api/orders/{id}/status` | Advance to next valid status; on `DELIVERED`, stores proof & credits earnings |

### Tracking
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/tracking/{orderId}` | Current location, route history, remaining distance, ETA, and Demo/GPS mode notice |
| POST | `/api/tracking/{orderId}/location` | Record Demo or Device GPS coordinate point |

### Platform Account Linking
| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/accounts` | List Zomato, Swiggy, and Amazon connection status |
| POST | `/api/accounts/connect` | Connect platform via configured adapter (Demo Mode by default) |
| DELETE | `/api/accounts/{id}` | Disconnect platform account |

### Profile, Shifts, Earnings, Wallet, Complaints, Reviews, Notifications & Support
| Method | Endpoint | Description |
|---|---|---|
| GET / PUT | `/api/profile` | View or update partner profile & vehicle details |
| PATCH | `/api/profile/availability` | Toggle `ONLINE` / `OFFLINE` availability |
| GET | `/api/shifts` | List scheduled, active, and completed shifts |
| POST | `/api/shifts/start` | Start scheduled or on-demand shift |
| POST | `/api/shifts/end` | End active shift and compute working minutes |
| GET | `/api/earnings/summary?range=WEEK` | Today/Week/Month totals, incentives, bonuses & 7-day chart |
| GET | `/api/earnings/history?range=MONTH&page=0&size=10` | Paginated per-order earnings breakdown |
| GET | `/api/payouts` | Weekly payout records and status |
| GET | `/api/wallet` | Wallet balances & issue-aware salary breakdown |
| GET | `/api/wallet/transactions?page=0&size=20` | Paginated wallet transaction ledger |
| POST | `/api/wallet/withdraw` | Withdraw available wallet balance to UPI/Bank |
| POST | `/api/wallet/calculate-salary` | Issue-based salary calculator simulation |
| GET | `/api/complaints/problems` | List all 53 DeliveryLog problems across 10 categories |
| GET | `/api/complaints?stage=ALL&category=ALL` | List complaints with messages and escalation stage |
| POST | `/api/complaints/customer-raise` | Stage 1: Customer raises complaint based on order condition |
| POST | `/api/complaints/{id}/analyze` | Stage 2: Company operations analyzes complaint |
| POST | `/api/complaints/{id}/escalate` | Stage 3: Authority escalates ticket onto delivery partner |
| POST | `/api/complaints/{id}/messages` | Stage 4: Partner resolves via Chat or Call log (gated on escalation) |
| POST | `/api/complaints/{id}/resolve` | Resolve escalated ticket & apply salary/wallet adjustment |
| GET | `/api/reviews` | Audience/customer reviews, comments & average rating |
| POST | `/api/reviews/order/{orderId}` | Add customer review & comment on delivered order |
| GET | `/api/notifications?page=0&size=20` | Paginated notifications + unread count |
| PATCH | `/api/notifications/{id}/read` | Mark notification as read |
| PATCH | `/api/notifications/read-all` | Mark all unread notifications as read |
| GET / POST | `/api/support/tickets` | List or create support tickets |
| GET | `/api/support/faqs` | Fetch Help Centre FAQs |
