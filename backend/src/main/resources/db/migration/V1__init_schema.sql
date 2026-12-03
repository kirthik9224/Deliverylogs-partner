-- DeliveryLog Normalized Database Schema (MySQL 8 & H2 MySQL-mode compatible)
-- 14 Core Tables

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    mobile_number VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'PARTNER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_mobile UNIQUE (mobile_number)
);

CREATE TABLE delivery_partners (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    partner_code VARCHAR(32) NOT NULL,
    vehicle_type VARCHAR(40) NOT NULL DEFAULT 'Motorcycle',
    vehicle_number VARCHAR(40) NOT NULL,
    license_number VARCHAR(60),
    city VARCHAR(80) NOT NULL DEFAULT 'Bengaluru',
    delivery_zone VARCHAR(80) NOT NULL DEFAULT 'Central Zone',
    availability_status VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    rating DECIMAL(3, 2) NOT NULL DEFAULT 4.85,
    total_completed_deliveries INT NOT NULL DEFAULT 0,
    profile_photo_url VARCHAR(512),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_partner_user UNIQUE (user_id),
    CONSTRAINT uk_partner_code UNIQUE (partner_code),
    CONSTRAINT fk_partner_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE rejection_reasons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL,
    label VARCHAR(120) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_rejection_reason_code UNIQUE (code)
);

CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(40) NOT NULL,
    platform VARCHAR(30) NOT NULL,
    pickup_name VARCHAR(140) NOT NULL,
    pickup_address VARCHAR(255) NOT NULL,
    pickup_lat DECIMAL(10, 7) NOT NULL,
    pickup_lng DECIMAL(10, 7) NOT NULL,
    dropoff_address VARCHAR(255) NOT NULL,
    dropoff_lat DECIMAL(10, 7) NOT NULL,
    dropoff_lng DECIMAL(10, 7) NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    customer_phone VARCHAR(25) NOT NULL,
    customer_notes VARCHAR(255),
    order_items_summary TEXT NOT NULL,
    item_count INT NOT NULL DEFAULT 1,
    order_value DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    estimated_distance_km DECIMAL(6, 2) NOT NULL,
    estimated_duration_min INT NOT NULL,
    estimated_earnings DECIMAL(10, 2) NOT NULL,
    proof_required BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(35) NOT NULL,
    assigned_partner_id BIGINT,
    accepted_at TIMESTAMP NULL,
    picked_up_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_orders_code UNIQUE (order_code),
    CONSTRAINT fk_order_partner FOREIGN KEY (assigned_partner_id) REFERENCES delivery_partners(id) ON DELETE SET NULL
);

CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_partner_status ON orders(assigned_partner_id, status);
CREATE INDEX idx_orders_platform ON orders(platform);

CREATE TABLE order_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    assignment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    rejection_reason_id BIGINT NULL,
    rejection_notes VARCHAR(255),
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assignment_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_reason FOREIGN KEY (rejection_reason_id) REFERENCES rejection_reasons(id) ON DELETE SET NULL
);

CREATE INDEX idx_assignments_partner ON order_assignments(partner_id, assignment_status);

CREATE TABLE order_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    changed_by_user_id BIGINT NULL,
    from_status VARCHAR(35),
    to_status VARCHAR(35) NOT NULL,
    note VARCHAR(255),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by_user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_status_history_order ON order_status_history(order_id, changed_at);

CREATE TABLE delivery_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    source_mode VARCHAR(20) NOT NULL DEFAULT 'DEMO',
    speed_kmh DECIMAL(5, 2),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_location_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_location_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE INDEX idx_locations_order_time ON delivery_locations(order_id, recorded_at);

CREATE TABLE platform_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    platform_name VARCHAR(30) NOT NULL,
    external_account_id VARCHAR(100),
    display_handle VARCHAR(120),
    connection_status VARCHAR(25) NOT NULL DEFAULT 'DISCONNECTED',
    integration_mode VARCHAR(20) NOT NULL DEFAULT 'DEMO',
    last_synced_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_partner_platform UNIQUE (partner_id, platform_name),
    CONSTRAINT fk_platform_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE TABLE shifts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    shift_title VARCHAR(100) NOT NULL,
    scheduled_start TIMESTAMP NOT NULL,
    scheduled_end TIMESTAMP NOT NULL,
    actual_start TIMESTAMP NULL,
    actual_end TIMESTAMP NULL,
    working_minutes INT NOT NULL DEFAULT 0,
    status VARCHAR(25) NOT NULL DEFAULT 'SCHEDULED',
    notes VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_shift_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE INDEX idx_shifts_partner_status ON shifts(partner_id, status);

CREATE TABLE payouts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    payout_reference VARCHAR(50) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    payout_status VARCHAR(25) NOT NULL DEFAULT 'PROCESSING',
    payment_method VARCHAR(60) NOT NULL DEFAULT 'Bank Transfer',
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_payout_ref UNIQUE (payout_reference),
    CONSTRAINT fk_payout_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE TABLE earnings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    payout_id BIGINT NULL,
    earning_type VARCHAR(30) NOT NULL DEFAULT 'DELIVERY_FEE',
    base_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    incentive_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    bonus_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    earned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_earning_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE,
    CONSTRAINT fk_earning_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
    CONSTRAINT fk_earning_payout FOREIGN KEY (payout_id) REFERENCES payouts(id) ON DELETE SET NULL
);

CREATE INDEX idx_earnings_partner_date ON earnings(partner_id, earned_at);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    category VARCHAR(30) NOT NULL,
    title VARCHAR(140) NOT NULL,
    message VARCHAR(500) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL
);

CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read, created_at);

CREATE TABLE delivery_proofs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    proof_type VARCHAR(30) NOT NULL DEFAULT 'PHOTO_AND_CONFIRMATION',
    image_data_url MEDIUMTEXT,
    customer_confirmation_code VARCHAR(20),
    recipient_name VARCHAR(120),
    notes VARCHAR(255),
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_proof_order UNIQUE (order_id),
    CONSTRAINT fk_proof_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_proof_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE TABLE support_tickets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    ticket_number VARCHAR(40) NOT NULL,
    category VARCHAR(40) NOT NULL,
    subject VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(25) NOT NULL DEFAULT 'OPEN',
    resolution_notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ticket_number UNIQUE (ticket_number),
    CONSTRAINT fk_ticket_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_tickets_user_status ON support_tickets(user_id, status);
