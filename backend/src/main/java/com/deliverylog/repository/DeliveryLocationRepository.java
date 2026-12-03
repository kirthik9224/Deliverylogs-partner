package com.deliverylog.repository;

import com.deliverylog.entity.DeliveryLocation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryLocationRepository extends JpaRepository<DeliveryLocation, Long> {
    List<DeliveryLocation> findByOrderIdOrderByRecordedAtAsc(Long orderId);
    Optional<DeliveryLocation> findTopByOrderIdOrderByRecordedAtDesc(Long orderId);
}
