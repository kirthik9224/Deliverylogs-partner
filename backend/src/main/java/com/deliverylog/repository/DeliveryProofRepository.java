package com.deliverylog.repository;

import com.deliverylog.entity.DeliveryProof;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryProofRepository extends JpaRepository<DeliveryProof, Long> {
    Optional<DeliveryProof> findByOrderId(Long orderId);
}
