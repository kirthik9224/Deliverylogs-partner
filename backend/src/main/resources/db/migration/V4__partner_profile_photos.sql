-- V4: Durable Partner Profile Photo Storage (TiDB / MySQL 8 & H2 MySQL-mode compatible)

CREATE TABLE partner_profile_photos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partner_id BIGINT NOT NULL,
    content_type VARCHAR(50) NOT NULL,
    file_size BIGINT NOT NULL,
    photo_data MEDIUMBLOB NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_photo_partner UNIQUE (partner_id),
    CONSTRAINT fk_photo_partner FOREIGN KEY (partner_id) REFERENCES delivery_partners(id) ON DELETE CASCADE
);
