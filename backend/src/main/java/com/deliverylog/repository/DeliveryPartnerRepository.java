package com.deliverylog.repository;

import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.enums.AvailabilityStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {
    @EntityGraph(attributePaths = "user")
    Optional<DeliveryPartner> findByUserId(Long userId);
    Optional<DeliveryPartner> findByPartnerCode(String partnerCode);

    @EntityGraph(attributePaths = "user")
    List<DeliveryPartner> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "user")
    Page<DeliveryPartner> findAllByOrderByIdAsc(Pageable pageable);

    @EntityGraph(attributePaths = "user")
    @Query("""
            SELECT p FROM DeliveryPartner p
            WHERE (:qPattern IS NULL
                   OR LOWER(p.partnerCode) LIKE :qPattern
                   OR LOWER(p.user.fullName) LIKE :qPattern
                   OR LOWER(p.user.email) LIKE :qPattern
                   OR LOWER(p.city) LIKE :qPattern)
            ORDER BY p.id ASC
            """)
    Page<DeliveryPartner> searchPartners(@Param("qPattern") String qPattern, Pageable pageable);

    long countByAvailabilityStatus(AvailabilityStatus status);
}
