package com.deliverylog.repository;

import com.deliverylog.entity.WalletTransaction;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Page<WalletTransaction> findByPartnerIdOrderByOccurredAtDesc(Long partnerId, Pageable pageable);
    List<WalletTransaction> findByPartnerIdOrderByOccurredAtDesc(Long partnerId);
}
