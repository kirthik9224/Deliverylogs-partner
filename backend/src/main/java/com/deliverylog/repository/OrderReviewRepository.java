package com.deliverylog.repository;

import com.deliverylog.entity.OrderReview;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderReviewRepository extends JpaRepository<OrderReview, Long> {
    Optional<OrderReview> findByOrderId(Long orderId);
    List<OrderReview> findByOrderIdIn(Collection<Long> orderIds);
    List<OrderReview> findByPartnerIdOrderByReviewedAtDesc(Long partnerId);
}
