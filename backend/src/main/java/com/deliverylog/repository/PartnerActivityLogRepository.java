package com.deliverylog.repository;

import com.deliverylog.entity.PartnerActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerActivityLogRepository extends JpaRepository<PartnerActivityLog, Long> {
    Page<PartnerActivityLog> findByPartnerIdOrderByOccurredAtDesc(Long partnerId, Pageable pageable);
}
