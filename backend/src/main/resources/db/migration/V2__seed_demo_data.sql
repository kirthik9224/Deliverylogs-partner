-- Seed Lookup Data & Initial Demo Records (MySQL 8 & H2 MySQL-mode compatible)

INSERT INTO rejection_reasons (code, label, description, active, sort_order) VALUES
('TOO_FAR', 'Pickup location too far', 'Distance to the merchant pickup point exceeds preferred radius.', TRUE, 1),
('TRAFFIC_HEAVY', 'Heavy traffic or road closure', 'Severe congestion or blocked route along pickup/drop-off corridor.', TRUE, 2),
('LOW_PAYOUT', 'Estimated payout too low', 'Compensation does not match estimated time and fuel cost.', TRUE, 3),
('SHIFT_ENDING', 'Shift ending soon', 'Scheduled shift is about to conclude.', TRUE, 4),
('VEHICLE_ISSUE', 'Vehicle or equipment issue', 'Temporary vehicle maintenance or battery/fuel limitation.', TRUE, 5),
('PERSONAL_BREAK', 'Taking a scheduled break', 'Partner requires a rest or meal break.', TRUE, 6);
