package com.deliverylog.repository;

import com.deliverylog.entity.Order;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.TimingStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"assignedPartner", "assignedPartner.user"})
    @Query("""
            SELECT o FROM Order o
            WHERE (:status IS NULL OR o.status = :status)
              AND (:qPattern IS NULL
                   OR LOWER(o.orderCode) LIKE :qPattern
                   OR LOWER(o.pickupName) LIKE :qPattern
                   OR LOWER(o.customerName) LIKE :qPattern)
            ORDER BY o.createdAt DESC
            """)
    Page<Order> searchAllOrders(
            @Param("status") OrderStatus status,
            @Param("qPattern") String qPattern,
            Pageable pageable);

    List<Order> findByAssignedPartnerIdAndStatusInOrderByCreatedAtDesc(Long partnerId, Collection<OrderStatus> statuses);
    List<Order> findByAssignedPartnerIdAndCreatedAtBetweenOrderByCreatedAtAsc(Long partnerId, LocalDateTime from, LocalDateTime to);
    List<Order> findByCreatedAtBetweenOrderByCreatedAtAsc(LocalDateTime from, LocalDateTime to);
    List<Order> findByStatusInAndExpectedDeliveryAtBefore(Collection<OrderStatus> statuses, LocalDateTime cutoff);
    long countByStatusIn(Collection<OrderStatus> statuses);
    long countByStatus(OrderStatus status);
    Page<Order> findByAssignedPartnerIdAndStatusInOrderByUpdatedAtDesc(Long partnerId, Collection<OrderStatus> statuses, Pageable pageable);
    Page<Order> findByAssignedPartnerIdAndStatusInAndTimingStatusOrderByUpdatedAtDesc(
            Long partnerId, Collection<OrderStatus> statuses, TimingStatus timingStatus, Pageable pageable);

    @Query("""
            SELECT o FROM Order o
            WHERE o.assignedPartner.id = :partnerId
              AND o.status IN :statuses
              AND (:timing IS NULL OR o.timingStatus = :timing)
              AND (:qPattern IS NULL
                   OR LOWER(o.orderCode) LIKE :qPattern
                   OR LOWER(o.pickupName) LIKE :qPattern
                   OR LOWER(o.customerName) LIKE :qPattern
                   OR LOWER(o.dropoffAddress) LIKE :qPattern)
            ORDER BY o.updatedAt DESC
            """)
    Page<Order> searchHistory(
            @Param("partnerId") Long partnerId,
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("timing") TimingStatus timing,
            @Param("qPattern") String qPattern,
            Pageable pageable);

    long countByAssignedPartnerIdAndStatus(Long partnerId, OrderStatus status);
    long countByAssignedPartnerIdAndStatusIn(Long partnerId, Collection<OrderStatus> statuses);
    long countByAssignedPartnerIdAndTimingStatus(Long partnerId, TimingStatus timingStatus);
}
