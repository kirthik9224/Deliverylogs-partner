-- V6: DeliveryLog V2 Operations, Attendance, Audit Trail, Activity Logs & Composite Indexes
-- Compatible with TiDB Cloud Starter, MySQL 8, and H2 MySQL mode

ALTER TABLE shifts ADD COLUMN reminder_sent BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE partner_attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    shift_id BIGINT NULL,
    attendance_date DATE NOT NULL,
    check_in_at TIMESTAMP NULL,
    check_out_at TIMESTAMP NULL,
    adherence_status VARCHAR(25) NOT NULL DEFAULT 'ON_TIME',
    worked_minutes INT NOT NULL DEFAULT 0,
    notes VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_att_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE,
    CONSTRAINT fk_att_shift FOREIGN KEY (shift_id) REFERENCES shifts(id) ON DELETE SET NULL
);

CREATE INDEX idx_att_partner_date ON partner_attendance(partner_id, attendance_date);

CREATE TABLE admin_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    target_entity VARCHAR(50) NOT NULL,
    target_id BIGINT NULL,
    summary VARCHAR(500) NOT NULL,
    request_id VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_audit_actor_time ON admin_audit_logs(actor_user_id, created_at);
CREATE INDEX idx_audit_target ON admin_audit_logs(target_entity, target_id);

CREATE TABLE partner_activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    activity_type VARCHAR(40) NOT NULL,
    reference_id BIGINT NULL,
    title VARCHAR(140) NOT NULL,
    description VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE INDEX idx_activity_partner_time ON partner_activity_logs(partner_id, occurred_at);

CREATE INDEX idx_orders_completed_at ON orders(assigned_partner_id, status, completed_at);
CREATE INDEX idx_complaints_stage_created ON complaints(workflow_stage, created_at);
CREATE INDEX idx_tickets_status_created ON support_tickets(status, created_at);
CREATE INDEX idx_shifts_start_status ON shifts(scheduled_start, status);
