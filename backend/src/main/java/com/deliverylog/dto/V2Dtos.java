package com.deliverylog.dto;

import com.deliverylog.entity.enums.AdherenceStatus;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.PayoutStatus;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.entity.enums.TimingStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Consolidated DTO definitions for DeliveryLog V2 Operations, Attendance, Analytics, Admin, and SSE. */
public final class V2Dtos {

    private V2Dtos() {}

    public record StreamTicketResponse(String ticket, long expiresInSeconds) {}

    public record CheckInRequest(@Size(max = 255) String notes) {}

    public record CheckOutRequest(@Size(max = 255) String notes) {}

    public record AttendanceItemResponse(
        Long id,
        Long shiftId,
        String shiftTitle,
        LocalDate attendanceDate,
        LocalDateTime checkInAt,
        LocalDateTime checkOutAt,
        AdherenceStatus adherenceStatus,
        Integer workedMinutes,
        String notes
    ) {}

    public record AttendanceSummary(
        long totalRecords,
        long onTimeDays,
        long lateDays,
        double adherencePct,
        int totalWorkedMinutes,
        boolean currentlyCheckedIn
    ) {}

    public record PagedAttendanceResponse(
        List<AttendanceItemResponse> content,
        AttendanceSummary summary,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record ActivityLogItem(
        Long id,
        String activityType,
        Long referenceId,
        String title,
        String description,
        LocalDateTime occurredAt
    ) {}

    public record PagedActivityResponse(
        List<ActivityLogItem> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AnalyticsSeriesPoint(
        String label,
        long deliveredCount,
        long cancelledOrRejectedCount,
        BigDecimal earnings
    ) {}

    public record PlatformMetricPoint(
        PlatformName platform,
        long ordersCount,
        BigDecimal earnings
    ) {}

    public record PeriodAnalyticsResponse(
        String scope,
        String period,
        LocalDate fromDate,
        LocalDate toDate,
        long totalOrders,
        long deliveredCount,
        long cancelledOrRejectedCount,
        double completionRatePct,
        double onTimeRatePct,
        double cancellationRatePct,
        BigDecimal totalEarnings,
        BigDecimal averageOrderEarning,
        double workedHours,
        List<AnalyticsSeriesPoint> series,
        List<PlatformMetricPoint> platformBreakdown
    ) {}

    public record AdminOverviewResponse(
        long totalPartners,
        long onlinePartners,
        long onDeliveryPartners,
        long offlinePartners,
        long pendingAssignments,
        long activeOrders,
        long deliveredOrdersTotal,
        long escalatedComplaints,
        long openSupportTickets,
        BigDecimal todaysFleetEarnings
    ) {}

    public record AdminCreateOrderRequest(
        @NotNull PlatformName platform,
        @NotBlank @Size(max = 140) String pickupName,
        @NotBlank @Size(max = 255) String pickupAddress,
        @NotBlank @Size(max = 255) String dropoffAddress,
        @NotBlank @Size(max = 120) String customerName,
        @NotBlank @Size(max = 25) String customerPhone,
        @Size(max = 255) String customerNotes,
        @NotBlank String orderItemsSummary,
        @Min(1) @Max(50) Integer itemCount,
        @NotNull @DecimalMin("1.00") BigDecimal orderValue,
        @NotNull @DecimalMin("0.50") BigDecimal estimatedDistanceKm,
        @NotNull @Min(5) @Max(180) Integer estimatedDurationMin,
        @NotNull @DecimalMin("10.00") BigDecimal estimatedEarnings,
        Long assignPartnerId
    ) {}

    public record AssignOrderRequest(@NotNull Long partnerId, @Size(max = 255) String note) {}

    public record AdminOrderSummary(
        Long id,
        String orderCode,
        PlatformName platform,
        String pickupName,
        String customerName,
        OrderStatus status,
        TimingStatus timingStatus,
        BigDecimal estimatedEarnings,
        Long assignedPartnerId,
        String assignedPartnerCode,
        String assignedPartnerName,
        LocalDateTime createdAt,
        LocalDateTime completedAt
    ) {}

    public record PagedAdminOrdersResponse(
        List<AdminOrderSummary> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record PartnerStatusRequest(@NotNull Boolean active, @Size(max = 255) String reason) {}

    public record AdminPartnerSummary(
        Long userId,
        Long partnerId,
        String partnerCode,
        String fullName,
        String email,
        String mobileNumber,
        String role,
        boolean active,
        AvailabilityStatus availabilityStatus,
        String city,
        String deliveryZone,
        String vehicleType,
        String vehicleNumber,
        BigDecimal rating,
        Integer totalCompletedDeliveries
    ) {}

    public record PagedAdminPartnersResponse(
        List<AdminPartnerSummary> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AdminCreateShiftRequest(
        @NotNull Long partnerId,
        @NotBlank @Size(max = 100) String shiftTitle,
        @NotNull LocalDateTime scheduledStart,
        @NotNull LocalDateTime scheduledEnd,
        @Size(max = 255) String notes
    ) {}

    public record AdminShiftSummary(
        Long id,
        Long partnerId,
        String partnerCode,
        String partnerName,
        String shiftTitle,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        LocalDateTime actualStart,
        LocalDateTime actualEnd,
        Integer workingMinutes,
        ShiftStatus status,
        String notes
    ) {}

    public record PagedAdminShiftsResponse(
        List<AdminShiftSummary> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AdminAuditLogResponse(
        Long id,
        String actorEmail,
        String actorName,
        String actionType,
        String targetEntity,
        Long targetId,
        String summary,
        String requestId,
        LocalDateTime createdAt
    ) {}

    public record PagedAuditLogsResponse(
        List<AdminAuditLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AdminAttendanceItem(
        Long id,
        Long partnerId,
        String partnerCode,
        String partnerName,
        Long shiftId,
        String shiftTitle,
        LocalDate attendanceDate,
        LocalDateTime checkInAt,
        LocalDateTime checkOutAt,
        AdherenceStatus adherenceStatus,
        Integer workedMinutes,
        String notes
    ) {}

    public record PagedAdminAttendanceResponse(
        List<AdminAttendanceItem> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AdminPayoutSummary(
        Long id,
        Long partnerId,
        String partnerCode,
        String partnerName,
        String payoutReference,
        LocalDate periodStart,
        LocalDate periodEnd,
        BigDecimal totalAmount,
        PayoutStatus payoutStatus,
        String paymentMethod,
        LocalDateTime paidAt
    ) {}

    public record PagedAdminPayoutsResponse(
        List<AdminPayoutSummary> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record AdminCreatePayoutRequest(
        @NotNull Long partnerId,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd,
        @NotNull @DecimalMin("1.00") BigDecimal totalAmount,
        @Size(max = 60) String paymentMethod
    ) {}
}
