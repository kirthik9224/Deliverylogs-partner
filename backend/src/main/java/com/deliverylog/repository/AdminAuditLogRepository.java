package com.deliverylog.repository;

import com.deliverylog.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    @EntityGraph(attributePaths = "actorUser")
    Page<AdminAuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
