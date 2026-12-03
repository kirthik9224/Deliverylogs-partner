package com.deliverylog.repository;

import com.deliverylog.entity.Order;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.TimingStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderCode(String orderCode);
    List<Order> findByAssignedPartnerIdAndStatusInOrderByCreatedAtDesc(Long partnerId, Collection<OrderStatus> statuses);
    Page<Order> findByAssignedPartnerIdAndStatusInOrderByUpdatedAtDesc(Long partnerId, Collection<OrderStatus> statuses, Pageable pageable);
    Page<Order> findByAssignedPartnerIdAndStatusInAndTimingStatusOrderByUpdatedAtDesc(
            Long partnerId, Collection<OrderStatus> statuses, TimingStatus timingStatus, Pageable pageable);
    long countByAssignedPartnerIdAndStatus(Long partnerId, OrderStatus status);
    long countByAssignedPartnerIdAndStatusIn(Long partnerId, Collection<OrderStatus> statuses);
    long countByAssignedPartnerIdAndTimingStatus(Long partnerId, TimingStatus timingStatus);
}
