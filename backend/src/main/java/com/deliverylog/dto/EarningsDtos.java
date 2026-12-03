package com.deliverylog.dto;

import com.deliverylog.entity.enums.EarningType;
import com.deliverylog.entity.enums.PayoutStatus;
import com.deliverylog.entity.enums.PlatformName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class EarningsDtos {

    private EarningsDtos() {}

    public record ChartPoint(
        String label,
        BigDecimal amount,
        long deliveries
    ) {}

    public record EarningsSummaryResponse(
        BigDecimal todaysEarnings,
        BigDecimal weeklyEarnings,
        BigDecimal monthlyEarnings,
        BigDecimal totalIncentives,
        BigDecimal totalBonuses,
        long totalCompletedDeliveries,
        List<ChartPoint> dailyChart
    ) {}

    public record EarningItemResponse(
        Long id,
        Long orderId,
        String orderCode,
        PlatformName platform,
        EarningType earningType,
        BigDecimal baseAmount,
        BigDecimal incentiveAmount,
        BigDecimal bonusAmount,
        BigDecimal totalAmount,
        LocalDateTime earnedAt,
        String description
    ) {}

    public record PagedEarningsResponse(
        List<EarningItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record PayoutResponse(
        Long id,
        String payoutReference,
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal totalAmount,
        PayoutStatus payoutStatus,
        String paymentMethod,
        LocalDateTime paidAt
    ) {}
}
