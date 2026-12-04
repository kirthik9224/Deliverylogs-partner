package com.deliverylog.repository;

import com.deliverylog.entity.Payout;
import com.deliverylog.entity.enums.PayoutStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayoutRepository extends JpaRepository<Payout, Long> {
    List<Payout> findByPartnerIdOrderByPeriodEndDesc(Long partnerId);

    @EntityGraph(attributePaths = {"partner", "partner.user"})
    Page<Payout> findAllByOrderByPeriodEndDescIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"partner", "partner.user"})
    Page<Payout> findByPayoutStatusOrderByPeriodEndDescIdDesc(PayoutStatus status, Pageable pageable);
}
