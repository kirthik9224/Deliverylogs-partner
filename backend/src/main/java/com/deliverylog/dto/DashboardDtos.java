package com.deliverylog.dto;

import java.math.BigDecimal;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {}

    public record DashboardSummaryResponse(
        PartnerDtos.ProfileResponse partner,
        long newAssignmentsCount,
        long activeDeliveriesCount,
        long completedDeliveriesCount,
        BigDecimal todaysEarnings,
        BigDecimal weeklyEarnings,
        BigDecimal walletBalance,
        long escalatedComplaintsCount,
        long unreadNotificationsCount,
        PartnerDtos.ShiftResponse activeShift,
        List<OrderDtos.OrderResponse> recentAssignments,
        List<OrderDtos.OrderResponse> activeOrders
    ) {}
}
