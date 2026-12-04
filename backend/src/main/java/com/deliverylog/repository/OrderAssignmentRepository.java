package com.deliverylog.repository;

import com.deliverylog.entity.OrderAssignment;
import com.deliverylog.entity.enums.AssignmentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderAssignmentRepository extends JpaRepository<OrderAssignment, Long> {
    List<OrderAssignment> findByPartnerIdAndAssignmentStatusOrderByAssignedAtDesc(Long partnerId, AssignmentStatus status);
    List<OrderAssignment> findByOrderId(Long orderId);
    Optional<OrderAssignment> findByOrderIdAndPartnerId(Long orderId, Long partnerId);
    long countByPartnerIdAndAssignmentStatus(Long partnerId, AssignmentStatus status);
}
