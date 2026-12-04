# DeliveryLog – Security Architecture

DeliveryLog applies defense-in-depth across authentication, authorization, financial transactions, file uploads, and HTTP transport security.

## 1. Authentication & Token Lifecycle
- **Password Hashing:** `BCryptPasswordEncoder` with strong-password enforcement on registration and reset (`^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,100}$`).
- **JWT Signing & Uniqueness:** HMAC-SHA256 tokens signed via configurable `JWT_SECRET` (minimum 32 chars). Every token includes a unique UUID `jti` claim (`Jwts.builder().id(...)`) plus explicit `"type"` (`access` vs `refresh`) to prevent cross-token misuse and hash collisions.
- **Persistent Refresh Token Revocation (`V5`):** Issued refresh tokens are stored as SHA-256 hex digests in `refresh_tokens`. Token rotation (`POST /api/auth/refresh`), explicit sign-out (`POST /api/auth/logout`), and password resets revoke prior tokens immediately.
- **Password Reset Tokens (`V5`):** Cryptographically random `SecureRandom` tokens (256-bit) are stored hashed (`SHA-256`) with a 15-minute expiry and single-use flag in `password_reset_tokens`. `POST /api/auth/forgot-password` returns a generic response without leaking user existence or raw tokens.
- **Rate Limiting:** `AuthRateLimitFilter` enforces a sliding-window limit per client IP on `POST /api/auth/**` (`app.security.auth-rate-limit-per-minute: 60`), returning HTTP `429 Too Many Requests`.

## 2. Role-Based Access Control (RBAC)
- Method-level security (`@EnableMethodSecurity`) protects all `/api/admin/**` routes and complaint escalation operations (`/api/complaints/{id}/analyze`, `/api/complaints/{id}/escalate`) with `@PreAuthorize("hasRole('ADMIN')")`.
- Partner penalty waivers during complaint resolution (`waivePenalty: true`) throw `AccessDeniedException` (`403`) for non-admin callers.
- Complaint timeline `senderRole` (`AUTHORITY` vs `PARTNER`) is derived strictly from the authenticated `UserPrincipal` role—request body spoofing is ignored.

## 3. Financial Integrity & Data Protection
- **Atomic Wallet Locking:** `WalletAccountRepository.findByPartnerIdForUpdate` uses `@Lock(LockModeType.PESSIMISTIC_WRITE)` inside `@Transactional` wallet credits, withdrawals, and complaint deductions to serialize concurrent balance updates and prevent overdrafts/double-spend.
- **CSV Injection Neutralization:** `/api/earnings/export` prefixes values starting with `=`, `+`, `-`, `@`, tab, or carriage return with `'` and properly escapes RFC-4180 quotes.
- **File Upload Hardening:** `/api/profile/photo` enforces max `2 MB` size and inspects raw magic bytes (`PNG` / `JPEG`) rather than trusting MIME headers or filenames.

## 4. Transport Headers & Observability
- `SecurityConfig` configures `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, and strict `Content-Security-Policy` headers alongside explicit `CORS_ALLOWED_ORIGINS`.
- `RequestCorrelationFilter` propagates or assigns `X-Request-Id` on every request/response and binds it to SLF4J MDC logs.
