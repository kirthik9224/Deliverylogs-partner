# DeliveryLog – Release Notes

## V2 Operations Platform (`V6` — Local Verified, Pending Production Rollout Approval)
- **Database (`V6__v2_operations_and_hardening.sql`):** Added `partner_attendance`, `admin_audit_logs`, `partner_activity_logs`, `shifts.reminder_sent`, and composite operational indexes (`26` total tables). Cleaned deprecated `TiDBDialect` property & tuned Hikari `max-lifetime: 240000` in `application-prod.yml`.
- **Admin Operations Console (`/admin`):** Expanded into 7 operational tabs (**Overview**, **Orders & Dispatch** with atomic `PESSIMISTIC_WRITE` assignment, **Complaints**, **Support Tickets**, **Partners** with search + suspend/activate + reset tokens, **Shifts** roster management, and **Fleet Analytics + Audit Trail**).
- **Partner Operations & Real-Time:** Added Daily Attendance check-in/out & adherence stats (`ShiftsPage`), `/activity` timeline (`ActivityPage`), single-use SSE stream tickets (`/api/events/ticket` -> `/api/events/stream`) + `30s` fallback sync (`useRealtimeEvents`), idempotent `@Scheduled` shift reminders, and category/unread filters on `NotificationsPage`.
- **Analytics, CSV Exports & Proof Hardening:** Added `DAILY`/`WEEKLY`/`MONTHLY` analytics (`DashboardPage`), formula-safe CSV exports for Order History, Wallet Ledger, and Admin Operations, magic-byte PNG/JPEG validation on delivery proof images, and a global Offline Banner (`AppLayout`).

---

## Live Production Baseline (`e56e229` / `V5`)

### Security & Role-Based Access Control
- Added `@PreAuthorize("hasRole('ADMIN')")` protection on `/api/admin/**` and complaint analysis/escalation endpoints (`/api/complaints/{id}/analyze`, `/api/complaints/{id}/escalate`).
- Enforced server-side `senderRole` derivation on complaint messages and blocked partner-initiated `waivePenalty: true` requests (`403 Forbidden`).
- Introduced `V5__auth_security_tokens.sql` (`refresh_tokens` and `password_reset_tokens`) supporting SHA-256 hashed refresh-token rotation, server-side `/api/auth/logout` revocation, and single-use 15-minute `/api/auth/reset-password` recovery.
- Added unique `jti` claims to JWT access and refresh tokens to eliminate same-second hash collisions.
- Enforced strong passwords (`InputValidationUtil.validateStrongPassword`) on registration and password reset, plus IP sliding-window rate limiting (`AuthRateLimitFilter`) on auth `POST` routes.
- Configured security response headers (`Content-Security-Policy`, `X-Frame-Options: DENY`, `Referrer-Policy`) and `X-Request-Id` MDC tracing (`RequestCorrelationFilter`).

### Financial Integrity & Data Layer
- Protected concurrent wallet debits/credits with `LockModeType.PESSIMISTIC_WRITE` (`WalletAccountRepository.findByPartnerIdForUpdate`).
- Eliminated N+1 order enrichment queries via batch repository lookups (`OrderStatusHistoryRepository`, `DeliveryProofRepository`, `OrderReviewRepository`) and `@EntityGraph` fetch plans.

### Partner & Admin Capabilities
- **Admin Operations Console (`/admin`):** Role-gated UI for reviewing/escalating customer complaints, managing partner support ticket statuses, and generating single-use password reset tokens.
- **Analytics, Search & Exports:** Added `PerformanceMetrics` cards on the Dashboard, searchable Order History (`?q=`), date/text-filtered Wallet Ledger, paginated UI controls (`PaginationBar`), and formula-safe CSV statement export (`GET /api/earnings/export`).
- **Shift Scheduling Guard:** Added `POST /api/shifts/schedule` (with `409 Conflict` overlap prevention) and `PATCH /api/shifts/{id}/cancel` (`ShiftStatus.CANCELLED`).
- **OpenAPI Documentation:** Added `springdoc-openapi-starter-webmvc-ui` (`/v3/api-docs`, `/swagger-ui.html`) with Bearer JWT schema.

---

## Previous Live Production Baseline (`09fd116` / `V4`)
- Added durable binary partner profile photo upload, replacement, deletion, and magic-byte validation via `V4__partner_profile_photos.sql` (`MEDIUMBLOB`).
- Standardized 10-digit Indian mobile validation (`^[6-9]\d{9}$`) across signup, login, and profile updates.
- Deployed live across Render (`deliverylog-backend`), TiDB Cloud Starter (Singapore), and GitHub Pages.
