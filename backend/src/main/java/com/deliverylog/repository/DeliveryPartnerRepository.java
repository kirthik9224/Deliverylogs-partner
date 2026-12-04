package com.deliverylog.repository;

import com.deliverylog.entity.DeliveryPartner;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {
    @EntityGraph(attributePaths = "user")
    Optional<DeliveryPartner> findByUserId(Long userId);
    Optional<DeliveryPartner> findByPartnerCode(String partnerCode);

    @EntityGraph(attributePaths = "user")
    List<DeliveryPartner> findAllByOrderByIdAsc();
}
