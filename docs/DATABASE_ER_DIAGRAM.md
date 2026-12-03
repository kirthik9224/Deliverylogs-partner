# DeliveryLog – Database Design & ER Diagram

DeliveryLog uses a normalized 14-table MySQL 8 schema managed via Flyway (`V1__init_schema.sql` and `V2__seed_demo_data.sql`).

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--|| delivery_partners : "has profile"
    users ||--o{ notifications : "receives"
    users ||--o{ support_tickets : "raises"
    users ||--o{ order_status_history : "changes"

    delivery_partners ||--o{ orders : "assigned to"
    delivery_partners ||--o{ order_assignments : "receives"
    delivery_partners ||--o{ delivery_locations : "logs"
    delivery_partners ||--o{ platform_accounts : "links"
    delivery_partners ||--o{ shifts : "works"
    delivery_partners ||--o{ earnings : "earns"
    delivery_partners ||--o{ payouts : "paid via"
    delivery_partners ||--o{ delivery_proofs : "submits"

    orders ||--o{ order_assignments : "dispatched via"
    orders ||--o{ order_status_history : "tracks"
    orders ||--o{ delivery_locations : "recorded for"
    orders ||--o| delivery_proofs : "verified by"
    orders ||--o{ earnings : "generates"
    orders ||--o{ notifications : "triggers"

    rejection_reasons ||--o{ order_assignments : "explains"
    payouts ||--o{ earnings : "settles"
```

## Core Tables Summary

1. **`users`** – Authentication accounts (`id`, `email` unique, `mobile_number` unique, `password_hash`, `role`, `active`).
2. **`delivery_partners`** – Partner metadata (`partner_code` unique, `vehicle_type`, `vehicle_number`, `license_number`, `city`, `delivery_zone`, `availability_status`, `rating`).
3. **`orders`** – Delivery orders across platforms (`order_code` unique, `platform`, pickup/drop-off addresses & coordinates, customer details, estimates, `proof_required`, `status`).
4. **`order_assignments`** – Partner assignment queue (`assignment_status`, optional `rejection_reason_id`, timestamps).
5. **`order_status_history`** – Immutable audit trail of every state transition (`from_status`, `to_status`, `note`, `changed_at`).
6. **`delivery_locations`** – GPS / Demo GPS coordinates logged per order (`latitude`, `longitude`, `source_mode`, `speed_kmh`).
7. **`platform_accounts`** – Zomato, Swiggy, and Amazon partner connections (`connection_status`, `integration_mode`, `last_synced_at`).
8. **`shifts`** – Scheduled, active, and completed shifts (`scheduled_start/end`, `actual_start/end`, `working_minutes`, `status`).
9. **`earnings`** – Per-order earnings (`base_amount`, `incentive_amount`, `bonus_amount`, `total_amount`, `earned_at`).
10. **`payouts`** – Weekly/periodic payout batches (`payout_reference` unique, `period_start/end`, `payout_status`).
11. **`notifications`** – Order, payment, and shift alerts (`category`, `is_read`, `read_at`).
12. **`delivery_proofs`** – Completion proof (`proof_type`, `image_data_url`, `customer_confirmation_code`, `recipient_name`).
13. **`support_tickets`** – Partner help-desk tickets (`ticket_number` unique, `category`, `priority`, `status`).
14. **`rejection_reasons`** – Lookup table of standardized rejection reasons (`code` unique, `label`, `sort_order`).
15. **`problem_catalog`** – 53 standardized Delivery, Refund/Payment, and Partner problems mapped to 10 categories with salary impact metadata.
16. **`order_reviews`** – Customer/audience ratings and comments linked to delivered orders.
17. **`complaints`** – 4-stage escalation tickets (`CUSTOMER_RAISED` -> `COMPANY_ANALYZING` -> `ESCALATED_TO_PARTNER` -> `RESOLVED`).
18. **`complaint_messages`** – Chat messages and call logs on escalated partner complaints.
19. **`wallet_accounts`** – Partner wallet balances (`available_balance`, `pending_balance`, `total_earned`, `total_deductions`, `total_withdrawn`).
20. **`wallet_transactions`** – Immutable credit/debit transaction ledger for order earnings, tips, issue adjustments, and withdrawals.
