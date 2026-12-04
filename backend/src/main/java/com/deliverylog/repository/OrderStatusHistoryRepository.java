package com.deliverylog.repository;

import com.deliverylog.entity.OrderStatusHistory;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {
    List<OrderStatusHistory> findByOrderIdOrderByChangedAtAsc(Long orderId);
    List<OrderStatusHistory> findByOrderIdInOrderByChangedAtAsc(Collection<Long> orderIds);
}
