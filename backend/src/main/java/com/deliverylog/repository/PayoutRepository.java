package com.deliverylog.repository;

import com.deliverylog.entity.Payout;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayoutRepository extends JpaRepository<Payout, Long> {
    List<Payout> findByPartnerIdOrderByPeriodEndDesc(Long partnerId);
}
