package com.deliverylog.repository;

import com.deliverylog.entity.Earning;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EarningRepository extends JpaRepository<Earning, Long> {
    Page<Earning> findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtDesc(
        Long partnerId, LocalDateTime start, LocalDateTime end, Pageable pageable);

    List<Earning> findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtAsc(
        Long partnerId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT COALESCE(SUM(e.totalAmount), 0) FROM Earning e WHERE e.partner.id = :partnerId AND e.earnedAt >= :start")
    BigDecimal sumTotalSince(@Param("partnerId") Long partnerId, @Param("start") LocalDateTime start);

    @Query("SELECT COALESCE(SUM(e.incentiveAmount), 0) FROM Earning e WHERE e.partner.id = :partnerId AND e.earnedAt >= :start")
    BigDecimal sumIncentivesSince(@Param("partnerId") Long partnerId, @Param("start") LocalDateTime start);

    @Query("SELECT COALESCE(SUM(e.bonusAmount), 0) FROM Earning e WHERE e.partner.id = :partnerId AND e.earnedAt >= :start")
    BigDecimal sumBonusesSince(@Param("partnerId") Long partnerId, @Param("start") LocalDateTime start);

    @Query("SELECT COALESCE(SUM(e.totalAmount), 0) FROM Earning e WHERE e.earnedAt >= :start AND e.earnedAt <= :end")
    BigDecimal sumTotalBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT e FROM Earning e WHERE e.earnedAt >= :start AND e.earnedAt < :end ORDER BY e.earnedAt ASC")
    List<Earning> findFleetEarningsInWindow(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            SELECT COALESCE(SUM(e.baseAmount), 0),
                   COALESCE(SUM(e.incentiveAmount), 0),
                   COALESCE(SUM(e.bonusAmount), 0)
            FROM Earning e
            WHERE e.partner.id = :partnerId AND e.earnedAt >= :start
            """)
    List<Object[]> summarizeComponentsSince(@Param("partnerId") Long partnerId, @Param("start") LocalDateTime start);
}
