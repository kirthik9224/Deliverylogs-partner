-- V3: Order Timing Classification, 53 Problem Catalog, Customer Reviews, Escalated Complaints & Chat/Call, Partner Wallet

ALTER TABLE orders ADD COLUMN expected_delivery_at TIMESTAMP NULL;
ALTER TABLE orders ADD COLUMN timing_status VARCHAR(20) NULL;
ALTER TABLE orders ADD COLUMN timing_variance_min INT NULL;
ALTER TABLE orders ADD COLUMN tip_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00;

CREATE TABLE problem_catalog (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    problem_number INT NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL,
    source_group VARCHAR(40) NOT NULL,
    salary_impact_type VARCHAR(30) NOT NULL DEFAULT 'NONE',
    default_impact_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_problem_number UNIQUE (problem_number),
    CONSTRAINT uk_problem_code UNIQUE (code)
);

CREATE TABLE order_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    platform VARCHAR(30) NOT NULL,
    rating INT NOT NULL,
    comment TEXT NOT NULL,
    reviewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_order UNIQUE (order_id),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE TABLE complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    complaint_number VARCHAR(40) NOT NULL,
    order_id BIGINT NULL,
    partner_id BIGINT NOT NULL,
    problem_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    raised_by_role VARCHAR(30) NOT NULL DEFAULT 'CUSTOMER',
    customer_name VARCHAR(120),
    order_condition VARCHAR(60),
    description TEXT NOT NULL,
    workflow_stage VARCHAR(35) NOT NULL DEFAULT 'CUSTOMER_RAISED',
    company_analysis_notes TEXT,
    authority_escalated_by VARCHAR(120),
    authority_notes TEXT,
    salary_impact_type VARCHAR(30) NOT NULL DEFAULT 'NONE',
    salary_impact_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    resolution_notes TEXT,
    escalated_at TIMESTAMP NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_complaint_number UNIQUE (complaint_number),
    CONSTRAINT fk_complaint_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
    CONSTRAINT fk_complaint_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE,
    CONSTRAINT fk_complaint_problem FOREIGN KEY (problem_id) REFERENCES problem_catalog(id)
);

CREATE INDEX idx_complaints_partner_stage ON complaints(partner_id, workflow_stage);

CREATE TABLE complaint_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    complaint_id BIGINT NOT NULL,
    sender_role VARCHAR(30) NOT NULL,
    sender_name VARCHAR(120) NOT NULL,
    channel_type VARCHAR(20) NOT NULL DEFAULT 'CHAT',
    message_text TEXT NOT NULL,
    call_duration_sec INT NULL,
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cmsg_complaint FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE
);

CREATE INDEX idx_cmsg_complaint ON complaint_messages(complaint_id, sent_at);

CREATE TABLE wallet_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    available_balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    pending_balance DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_earned DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_deductions DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_withdrawn DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    payout_account_label VARCHAR(120) NOT NULL DEFAULT 'UPI / Bank Account •••• 4821',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wallet_partner UNIQUE (partner_id),
    CONSTRAINT fk_wallet_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);

CREATE TABLE wallet_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    complaint_id BIGINT NULL,
    tx_reference VARCHAR(50) NOT NULL,
    tx_type VARCHAR(30) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    balance_after DECIMAL(12, 2) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'COMPLETED',
    destination VARCHAR(120),
    description VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wallet_tx_ref UNIQUE (tx_reference),
    CONSTRAINT fk_wtx_wallet FOREIGN KEY (wallet_id) REFERENCES wallet_accounts(id) ON DELETE CASCADE,
    CONSTRAINT fk_wtx_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE,
    CONSTRAINT fk_wtx_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
    CONSTRAINT fk_wtx_complaint FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE SET NULL
);

CREATE INDEX idx_wtx_partner_time ON wallet_transactions(partner_id, occurred_at);

-- Seed all 53 DeliveryLog problem items mapped to the 10 recommended categories
INSERT INTO problem_catalog (problem_number, code, name, category, source_group, salary_impact_type, default_impact_amount) VALUES
(1, 'ORDER_DELIVERED', 'Order Delivered', 'Order Issues', 'Delivery order problems', 'NONE', 0.00),
(2, 'ORDER_NOT_DELIVERED', 'Order Not Delivered', 'Order Issues', 'Delivery order problems', 'PENALTY', 75.00),
(3, 'WRONG_ORDER_DELIVERED', 'Wrong Order Delivered', 'Order Issues', 'Delivery order problems', 'PENALTY', 50.00),
(4, 'MISSING_ITEMS', 'Missing Items', 'Order Issues', 'Delivery order problems', 'PENALTY', 30.00),
(5, 'PARTIAL_DELIVERY', 'Partial Delivery', 'Order Issues', 'Delivery order problems', 'PENALTY', 25.00),
(6, 'CUSTOMER_NOT_AVAILABLE', 'Customer Not Available', 'Customer Issues', 'Delivery order problems', 'NONE', 0.00),
(7, 'CUSTOMER_REFUSED_ORDER', 'Customer Refused Order', 'Customer Issues', 'Delivery order problems', 'NONE', 0.00),
(8, 'CUSTOMER_CANCELLED_ORDER', 'Customer Cancelled Order', 'Customer Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 20.00),
(9, 'RESTAURANT_CANCELLED_ORDER', 'Restaurant Cancelled Order', 'Restaurant Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 20.00),
(10, 'ORDER_REJECTED', 'Order Rejected', 'Order Issues', 'Delivery order problems', 'NONE', 0.00),
(11, 'ORDER_UNASSIGNED', 'Order Unassigned', 'Order Issues', 'Delivery order problems', 'NONE', 0.00),
(12, 'ORDER_DELAYED', 'Order Delayed', 'Order Issues', 'Delivery order problems', 'PENALTY', 20.00),
(13, 'PICKUP_DELAYED', 'Pickup Delayed', 'Delivery Issues', 'Delivery order problems', 'NONE', 0.00),
(14, 'DELIVERY_DELAYED', 'Delivery Delayed', 'Delivery Issues', 'Delivery order problems', 'PENALTY', 25.00),
(15, 'RESTAURANT_CLOSED', 'Restaurant Closed', 'Restaurant Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 25.00),
(16, 'RESTAURANT_ORDER_NOT_READY', 'Restaurant Order Not Ready', 'Restaurant Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 15.00),
(17, 'INCORRECT_PICKUP_LOCATION', 'Incorrect Pickup Location', 'Restaurant Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 20.00),
(18, 'INCORRECT_DELIVERY_ADDRESS', 'Incorrect Delivery Address', 'Customer Issues', 'Delivery order problems', 'CREDIT_ADJUSTMENT', 25.00),
(19, 'CUSTOMER_UNREACHABLE', 'Customer Unreachable', 'Customer Issues', 'Delivery order problems', 'NONE', 0.00),
(20, 'DELIVERY_FAILED', 'Delivery Failed', 'Delivery Issues', 'Delivery order problems', 'PENALTY', 40.00),
(21, 'REFUND_REQUESTED', 'Refund Requested', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(22, 'REFUND_INITIATED', 'Refund Initiated', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(23, 'REFUND_COMPLETED', 'Refund Completed', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(24, 'REFUND_PENDING', 'Refund Pending', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(25, 'REFUND_REJECTED', 'Refund Rejected', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(26, 'REFUND_NOT_RECEIVED', 'Refund Not Received', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(27, 'PARTIAL_REFUND', 'Partial Refund', 'Refund Issues', 'Refund and payment problems', 'NONE', 0.00),
(28, 'PAYMENT_FAILED', 'Payment Failed', 'Payment Issues', 'Refund and payment problems', 'NONE', 0.00),
(29, 'PAYMENT_PENDING', 'Payment Pending', 'Payment Issues', 'Refund and payment problems', 'NONE', 0.00),
(30, 'EARNINGS_NOT_CREDITED', 'Earnings Not Credited', 'Earnings Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 75.00),
(31, 'INCORRECT_EARNINGS', 'Incorrect Earnings', 'Earnings Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 35.00),
(32, 'INCENTIVE_NOT_RECEIVED', 'Incentive Not Received', 'Earnings Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 50.00),
(33, 'BONUS_MISSING', 'Bonus Missing', 'Earnings Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 40.00),
(34, 'TIP_NOT_CREDITED', 'Tip Not Credited', 'Earnings Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 30.00),
(35, 'PAYOUT_DELAYED', 'Payout Delayed', 'Earnings Issues', 'Refund and payment problems', 'NONE', 0.00),
(36, 'PAYOUT_FAILED', 'Payout Failed', 'Earnings Issues', 'Refund and payment problems', 'NONE', 0.00),
(37, 'DUPLICATE_DEDUCTION', 'Duplicate Deduction', 'Penalty Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 50.00),
(38, 'UNEXPLAINED_EARNINGS_DEDUCTION', 'Unexplained Earnings Deduction', 'Penalty Issues', 'Refund and payment problems', 'CREDIT_ADJUSTMENT', 45.00),
(39, 'ACCOUNT_BLOCKED', 'Account Blocked', 'Account Issues', 'Delivery partner problems', 'NONE', 0.00),
(40, 'ACCOUNT_SUSPENDED', 'Account Suspended', 'Account Issues', 'Delivery partner problems', 'NONE', 0.00),
(41, 'LOGIN_PROBLEM', 'Login Problem', 'Account Issues', 'Delivery partner problems', 'NONE', 0.00),
(42, 'GPS_NOT_WORKING', 'GPS Not Working', 'Technical Issues', 'Delivery partner problems', 'NONE', 0.00),
(43, 'APP_CRASHED', 'App Crashed', 'Technical Issues', 'Delivery partner problems', 'NONE', 0.00),
(44, 'NETWORK_PROBLEM', 'Network Problem', 'Technical Issues', 'Delivery partner problems', 'NONE', 0.00),
(45, 'ORDER_ASSIGNMENT_NOT_RECEIVED', 'Order Assignment Not Received', 'Order Issues', 'Delivery partner problems', 'NONE', 0.00),
(46, 'DISTANCE_MISMATCH', 'Distance Mismatch', 'Delivery Issues', 'Delivery partner problems', 'CREDIT_ADJUSTMENT', 25.00),
(47, 'WRONG_DELIVERY_INSTRUCTIONS', 'Wrong Delivery Instructions', 'Delivery Issues', 'Delivery partner problems', 'NONE', 0.00),
(48, 'CUSTOMER_COMPLAINT', 'Customer Complaint', 'Customer Issues', 'Delivery partner problems', 'PENALTY', 40.00),
(49, 'RESTAURANT_COMPLAINT', 'Restaurant Complaint', 'Restaurant Issues', 'Delivery partner problems', 'PENALTY', 35.00),
(50, 'PENALTY_CHARGED', 'Penalty Charged', 'Penalty Issues', 'Delivery partner problems', 'PENALTY', 50.00),
(51, 'INCENTIVE_ELIGIBILITY_ISSUE', 'Incentive Eligibility Issue', 'Account Issues', 'Delivery partner problems', 'CREDIT_ADJUSTMENT', 50.00),
(52, 'WORKING_HOURS_MISMATCH', 'Working Hours Mismatch', 'Account Issues', 'Delivery partner problems', 'NONE', 0.00),
(53, 'ATTENDANCE_MISMATCH', 'Attendance Mismatch', 'Account Issues', 'Delivery partner problems', 'NONE', 0.00);
