# DeliveryLog – Database Design & ER Diagram

DeliveryLog uses a normalized **26-table** relational schema managed sequentially via **Flyway** across TiDB Cloud Starter (production), MySQL 8 (dev), and H2 MySQL-mode (local & automated integration tests):

- `V1__init_schema.sql` — Core partner, order, location, shift, earnings, payout, notification, proof, support, and rejection lookup tables (`14` tables)
- `V2__seed_demo_data.sql` — Standardized lookup seed records
- `V3__complaints_reviews_wallet.sql` — Complaint problems, reviews, complaints, messages, wallet accounts & ledger (`6` tables)
- `V4__partner_profile_photos.sql` — Durable `MEDIUMBLOB` partner profile avatar table (`1` table)
- `V5__auth_security_tokens.sql` — Hashed refresh-token revocation & single-use password reset token tables (`2` tables)
- `V6__v2_operations_and_hardening.sql` — Attendance check-in/adherence, admin audit trail, partner activity logs, `shifts.reminder_sent`, & composite performance indexes (`3` tables)

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--|| delivery_partners : "has profile"
    users ||--o{ notifications : "receives"
    users ||--o{ support_tickets : "raises"
    users ||--o{ order_status_history : "changes"
    users ||--o{ refresh_tokens : "holds"
    users ||--o{ password_reset_tokens : "requests"

    delivery_partners ||--o| partner_profile_photos : "stores avatar"
    delivery_partners ||--|| wallet_accounts : "owns balance"
    delivery_partners ||--o{ wallet_transactions : "records ledger"
    delivery_partners ||--o{ orders : "assigned to"
    delivery_partners ||--o{ order_assignments : "receives"
    delivery_partners ||--o{ delivery_locations : "logs"
    delivery_partners ||--o{ platform_accounts : "links"
    delivery_partners ||--o{ shifts : "works"
    delivery_partners ||--o{ earnings : "earns"
    delivery_partners ||--o{ payouts : "paid via"
    delivery_partners ||--o{ delivery_proofs : "submits"
    delivery_partners ||--o{ complaints : "involved in"

    orders ||--o{ order_assignments : "dispatched via"
    orders ||--o{ order_status_history : "tracks"
    orders ||--o{ delivery_locations : "recorded for"
    orders ||--o| delivery_proofs : "verified by"
    orders ||--o{ earnings : "generates"
    orders ||--o{ notifications : "triggers"
    orders ||--o{ order_reviews : "rated by"
    orders ||--o{ complaints : "triggers"

    problem_catalog ||--o{ complaints : "classifies"
    complaints ||--o{ complaint_messages : "contains"
    rejection_reasons ||--o{ order_assignments : "explains"
    payouts ||--o{ earnings : "settles"
```

## All 23 Tables Summary

1. **`users`** – Authentication accounts (`id`, `email` unique, `mobile_number` unique, `password_hash`, `role` [`PARTNER`/`ADMIN`], `active`).
2. **`delivery_partners`** – Partner metadata (`partner_code` unique, `vehicle_type`, `vehicle_number`, `license_number`, `city`, `delivery_zone`, `availability_status`, `rating`).
3. **`orders`** – Delivery orders across platforms (`order_code` unique, `platform`, addresses/coordinates, `proof_required`, `status`).
4. **`order_assignments`** – Partner assignment queue (`assignment_status`, optional `rejection_reason_id`, timestamps).
5. **`order_status_history`** – Immutable audit trail of every state transition (`from_status`, `to_status`, `note`, `changed_at`).
6. **`delivery_locations`** – GPS / Demo GPS coordinates logged per order (`latitude`, `longitude`, `source_mode`, `speed_kmh`).
7. **`platform_accounts`** – Zomato, Swiggy, and Amazon connections (`connection_status`, `integration_mode`, `last_synced_at`).
8. **`shifts`** – Scheduled, active, completed, and `CANCELLED` shifts (`scheduled_start/end`, `actual_start/end`, `working_minutes`, `status`).
9. **`earnings`** – Per-order earnings (`base_amount`, `incentive_amount`, `bonus_amount`, `total_amount`, `earned_at`).
10. **`payouts`** – Weekly/periodic payout batches (`payout_reference` unique, `period_start/end`, `payout_status`).
11. **`notifications`** – Order, payment, and shift alerts (`category`, `is_read`, `read_at`).
12. **`delivery_proofs`** – Completion proof (`proof_type`, `image_data_url`, `customer_confirmation_code`, `recipient_name`).
13. **`support_tickets`** – Partner help-desk tickets (`ticket_number` unique, `category`, `priority`, `status`).
14. **`rejection_reasons`** – Standardized order rejection reasons (`code` unique, `label`, `sort_order`).
15. **`problem_catalog`** – 53 standardized delivery, payment, and partner problems mapped to 10 categories (`V3`).
16. **`order_reviews`** – Customer ratings and comments linked to delivered orders (`V3`).
17. **`complaints`** – 4-stage escalation tickets (`CUSTOMER_RAISED` -> `COMPANY_ANALYZING` -> `ESCALATED_TO_PARTNER` -> `RESOLVED`) (`V3`).
18. **`complaint_messages`** – Chat messages and call logs on complaints (`sender_role` server-verified) (`V3`).
19. **`wallet_accounts`** – Partner wallet balances (`available_balance`, `pending_balance`, `total_earned`, `total_deductions`, `total_withdrawn`) (`V3`).
20. **`wallet_transactions`** – Immutable credit/debit ledger (`V3`).
21. **`partner_profile_photos`** – Binary avatar storage (`partner_id` unique FK `ON DELETE CASCADE`, `content_type`, `file_size`, `photo_data MEDIUMBLOB`, `updated_at`) (`V4`).
22. **`refresh_tokens`** – Persisted SHA-256 `token_hash` (unique) with `revoked`, `expires_at`, and `idx_refresh_user` (`V5`).
23. **`password_reset_tokens`** – Persisted SHA-256 `token_hash` (unique) with single-use `used`, 15-min `expires_at`, and `idx_reset_user` (`V5`).
24. **`partner_attendance`** – Daily partner check-in/out & shift adherence grading (`ON_TIME`/`LATE`/`worked_minutes`) (`V6`).
25. **`admin_audit_logs`** – Immutable audit trail of privileged admin actions with actor & `X-Request-Id` (`V6`).
26. **`partner_activity_logs`** – Chronological operational activity timeline per partner (`V6`).
