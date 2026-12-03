package com.deliverylog.dto;

import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.entity.enums.TimingStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {}

    public record OrderResponse(
        Long id,
        String orderCode,
        PlatformName platform,
        String pickupName,
        String pickupAddress,
        BigDecimal pickupLat,
        BigDecimal pickupLng,
        String dropoffAddress,
        BigDecimal dropoffLat,
        BigDecimal dropoffLng,
        String customerName,
        String customerPhone,
        String customerNotes,
        String orderItemsSummary,
        Integer itemCount,
        BigDecimal orderValue,
        BigDecimal estimatedDistanceKm,
        Integer estimatedDurationMin,
        BigDecimal estimatedEarnings,
        Boolean proofRequired,
        OrderStatus status,
        LocalDateTime acceptedAt,
        LocalDateTime pickedUpAt,
        LocalDateTime completedAt,
        LocalDateTime expectedDeliveryAt,
        TimingStatus timingStatus,
        Integer timingVarianceMin,
        BigDecimal tipAmount,
        LocalDateTime createdAt,
        List<StatusHistoryItem> statusHistory,
        DeliveryProofResponse deliveryProof,
        ComplaintDtos.OrderReviewResponse review
    ) {}

    public record StatusHistoryItem(
        Long id,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        String note,
        LocalDateTime changedAt
    ) {}

    public record RejectionReasonResponse(
        Long id,
        String code,
        String label,
        String description
    ) {}

    public record RejectOrderRequest(
        @NotNull(message = "Rejection reason is required")
        Long rejectionReasonId,
        String notes
    ) {}

    public record UpdateOrderStatusRequest(
        @NotNull(message = "Target status is required")
        OrderStatus targetStatus,
        String note,
        String proofType,
        String imageDataUrl,
        String customerConfirmationCode,
        String recipientName,
        String proofNotes
    ) {}

    public record DeliveryProofResponse(
        Long id,
        String proofType,
        String imageDataUrl,
        String customerConfirmationCode,
        String recipientName,
        String notes,
        LocalDateTime submittedAt
    ) {}

    public record OrderCompletionResponse(
        OrderResponse order,
        BigDecimal baseAmount,
        BigDecimal incentiveAmount,
        BigDecimal bonusAmount,
        BigDecimal totalEarned,
        LocalDateTime completedAt
    ) {}

    public record OrderStatusUpdateResponse(
        OrderResponse order,
        OrderCompletionResponse completion
    ) {}

    public record PagedOrdersResponse(
        List<OrderResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}
}
