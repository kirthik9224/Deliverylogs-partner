package com.deliverylog.repository;

import com.deliverylog.entity.WalletTransaction;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Page<WalletTransaction> findByPartnerIdOrderByOccurredAtDesc(Long partnerId, Pageable pageable);
    List<WalletTransaction> findByPartnerIdOrderByOccurredAtDesc(Long partnerId);

    @Query("""
            SELECT t FROM WalletTransaction t
            WHERE t.partner.id = :partnerId
              AND (:fromTime IS NULL OR t.occurredAt >= :fromTime)
              AND (:toTime IS NULL OR t.occurredAt <= :toTime)
              AND (:qPattern IS NULL
                   OR LOWER(t.txReference) LIKE :qPattern
                   OR LOWER(t.txType) LIKE :qPattern
                   OR LOWER(t.description) LIKE :qPattern)
            ORDER BY t.occurredAt DESC
            """)
    Page<WalletTransaction> searchTransactions(
            @Param("partnerId") Long partnerId,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            @Param("qPattern") String qPattern,
            Pageable pageable);

    @Query("""
            SELECT t.txType, COALESCE(SUM(t.amount), 0)
            FROM WalletTransaction t
            WHERE t.partner.id = :partnerId
              AND t.txType IN ('TIP', 'ISSUE_REIMBURSEMENT', 'ISSUE_PENALTY')
            GROUP BY t.txType
            """)
    List<Object[]> sumPartnerAdjustmentsByType(@Param("partnerId") Long partnerId);
}
