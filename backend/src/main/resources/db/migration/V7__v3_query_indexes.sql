-- V7: Query performance indexes for fleet earnings window, wallet summary grouping & payout batches
-- Compatible with TiDB Cloud Starter, MySQL 8, and H2 MySQL mode

CREATE INDEX idx_earnings_earned_at ON earnings(earned_at);
CREATE INDEX idx_wallet_tx_partner_type ON wallet_transactions(partner_id, tx_type);
CREATE INDEX idx_payouts_status_period ON payouts(payout_status, period_end);
