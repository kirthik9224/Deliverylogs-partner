package com.deliverylog.mapper;

import com.deliverylog.dto.*;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.ConnectionStatus;
import com.deliverylog.integration.PlatformAdapter;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DeliveryLogMapper {

    public PartnerDtos.ProfileResponse toProfileResponse(DeliveryPartner partner) {
        User user = partner.getUser();
        return new PartnerDtos.ProfileResponse(
                user.getId(),
                partner.getId(),
                partner.getPartnerCode(),
                user.getFullName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole().name(),
                partner.getVehicleType(),
                partner.getVehicleNumber(),
                partner.getLicenseNumber(),
                partner.getCity(),
                partner.getDeliveryZone(),
                partner.getAvailabilityStatus(),
                partner.getRating(),
                partner.getTotalCompletedDeliveries(),
                partner.getProfilePhotoUrl()
        );
    }

    public OrderDtos.OrderResponse toOrderResponse(
            Order order,
            List<OrderStatusHistory> history,
            DeliveryProof proof,
            OrderReview review) {
        List<OrderDtos.StatusHistoryItem> historyItems = history == null
                ? List.of()
                : history.stream()
                        .map(h -> new OrderDtos.StatusHistoryItem(
                                h.getId(),
                                h.getFromStatus(),
                                h.getToStatus(),
                                h.getNote(),
                                h.getChangedAt()))
                        .toList();

        OrderDtos.DeliveryProofResponse proofDto = proof == null
                ? null
                : new OrderDtos.DeliveryProofResponse(
                        proof.getId(),
                        proof.getProofType(),
                        proof.getImageDataUrl(),
                        proof.getCustomerConfirmationCode(),
                        proof.getRecipientName(),
                        proof.getNotes(),
                        proof.getSubmittedAt());

        ComplaintDtos.OrderReviewResponse reviewDto = review == null
                ? null
                : toOrderReviewResponse(review);

        return new OrderDtos.OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getPlatform(),
                order.getPickupName(),
                order.getPickupAddress(),
                order.getPickupLat(),
                order.getPickupLng(),
                order.getDropoffAddress(),
                order.getDropoffLat(),
                order.getDropoffLng(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getCustomerNotes(),
                order.getOrderItemsSummary(),
                order.getItemCount(),
                order.getOrderValue(),
                order.getEstimatedDistanceKm(),
                order.getEstimatedDurationMin(),
                order.getEstimatedEarnings(),
                order.getProofRequired(),
                order.getStatus(),
                order.getAcceptedAt(),
                order.getPickedUpAt(),
                order.getCompletedAt(),
                order.getExpectedDeliveryAt(),
                order.getTimingStatus(),
                order.getTimingVarianceMin(),
                order.getTipAmount(),
                order.getCreatedAt(),
                historyItems,
                proofDto,
                reviewDto
        );
    }

    public ComplaintDtos.OrderReviewResponse toOrderReviewResponse(OrderReview r) {
        return new ComplaintDtos.OrderReviewResponse(
                r.getId(),
                r.getOrder().getId(),
                r.getOrder().getOrderCode(),
                r.getCustomerName(),
                r.getPlatform(),
                r.getRating(),
                r.getComment(),
                r.getReviewedAt()
        );
    }

    public ComplaintDtos.ProblemCatalogResponse toProblemCatalogResponse(ProblemCatalog p) {
        return new ComplaintDtos.ProblemCatalogResponse(
                p.getId(),
                p.getProblemNumber(),
                p.getCode(),
                p.getName(),
                p.getCategory(),
                p.getSourceGroup(),
                p.getSalaryImpactType(),
                p.getDefaultImpactAmount()
        );
    }

    public ComplaintDtos.ComplaintMessageResponse toComplaintMessageResponse(ComplaintMessage m) {
        return new ComplaintDtos.ComplaintMessageResponse(
                m.getId(),
                m.getSenderRole(),
                m.getSenderName(),
                m.getChannelType(),
                m.getMessageText(),
                m.getCallDurationSec(),
                m.getSentAt()
        );
    }

    public ComplaintDtos.ComplaintResponse toComplaintResponse(Complaint c, List<ComplaintMessage> messages) {
        List<ComplaintDtos.ComplaintMessageResponse> msgDtos = messages == null
                ? List.of()
                : messages.stream().map(this::toComplaintMessageResponse).toList();
        return new ComplaintDtos.ComplaintResponse(
                c.getId(),
                c.getComplaintNumber(),
                c.getOrder() != null ? c.getOrder().getId() : null,
                c.getOrder() != null ? c.getOrder().getOrderCode() : null,
                c.getOrder() != null ? c.getOrder().getPlatform() : null,
                c.getProblem().getId(),
                c.getProblem().getProblemNumber(),
                c.getProblem().getName(),
                c.getCategory(),
                c.getRaisedByRole(),
                c.getCustomerName(),
                c.getOrderCondition(),
                c.getDescription(),
                c.getWorkflowStage(),
                c.getCompanyAnalysisNotes(),
                c.getAuthorityEscalatedBy(),
                c.getAuthorityNotes(),
                c.getSalaryImpactType(),
                c.getSalaryImpactAmount(),
                c.getResolutionNotes(),
                c.getEscalatedAt(),
                c.getResolvedAt(),
                c.getCreatedAt(),
                msgDtos
        );
    }

    public WalletDtos.WalletTransactionResponse toWalletTransactionResponse(WalletTransaction tx) {
        return new WalletDtos.WalletTransactionResponse(
                tx.getId(),
                tx.getTxReference(),
                tx.getOrder() != null ? tx.getOrder().getId() : null,
                tx.getComplaint() != null ? tx.getComplaint().getId() : null,
                tx.getTxType(),
                tx.getDirection(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getStatus(),
                tx.getDestination(),
                tx.getDescription(),
                tx.getOccurredAt()
        );
    }

    public PartnerDtos.PlatformAccountResponse toPlatformAccountResponse(
            PlatformAccount account,
            PlatformAdapter adapter) {
        String notice = account.getConnectionStatus() == ConnectionStatus.CONNECTED
                ? ("LIVE".equals(account.getIntegrationMode())
                        ? "Connected via live partner API."
                        : "Demo Mode: Simulated platform connection active. Configure official API keys for production sync.")
                : "Not connected. Connect in Demo Mode to test multi-platform sync.";

        return new PartnerDtos.PlatformAccountResponse(
                account.getId(),
                account.getPlatformName(),
                adapter.displayName(),
                account.getExternalAccountId(),
                account.getDisplayHandle(),
                account.getConnectionStatus(),
                account.getIntegrationMode(),
                account.getLastSyncedAt(),
                notice
        );
    }

    public PartnerDtos.ShiftResponse toShiftResponse(Shift shift) {
        return new PartnerDtos.ShiftResponse(
                shift.getId(),
                shift.getShiftTitle(),
                shift.getScheduledStart(),
                shift.getScheduledEnd(),
                shift.getActualStart(),
                shift.getActualEnd(),
                shift.getWorkingMinutes(),
                shift.getStatus(),
                shift.getNotes()
        );
    }

    public TrackingDtos.LocationPointResponse toLocationPointResponse(DeliveryLocation loc) {
        return new TrackingDtos.LocationPointResponse(
                loc.getId(),
                loc.getLatitude(),
                loc.getLongitude(),
                loc.getSourceMode(),
                loc.getSpeedKmh(),
                loc.getRecordedAt()
        );
    }

    public EarningsDtos.EarningItemResponse toEarningItemResponse(Earning earning) {
        Order order = earning.getOrder();
        return new EarningsDtos.EarningItemResponse(
                earning.getId(),
                order != null ? order.getId() : null,
                order != null ? order.getOrderCode() : null,
                order != null ? order.getPlatform() : null,
                earning.getEarningType(),
                earning.getBaseAmount(),
                earning.getIncentiveAmount(),
                earning.getBonusAmount(),
                earning.getTotalAmount(),
                earning.getEarnedAt(),
                earning.getDescription()
        );
    }

    public EarningsDtos.PayoutResponse toPayoutResponse(Payout payout) {
        return new EarningsDtos.PayoutResponse(
                payout.getId(),
                payout.getPayoutReference(),
                payout.getPeriodStart(),
                payout.getPeriodEnd(),
                payout.getTotalAmount(),
                payout.getPayoutStatus(),
                payout.getPaymentMethod(),
                payout.getPaidAt()
        );
    }

    public SupportDtos.NotificationResponse toNotificationResponse(Notification n) {
        return new SupportDtos.NotificationResponse(
                n.getId(),
                n.getOrder() != null ? n.getOrder().getId() : null,
                n.getCategory(),
                n.getTitle(),
                n.getMessage(),
                n.getIsRead(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }

    public SupportDtos.SupportTicketResponse toSupportTicketResponse(SupportTicket t) {
        return new SupportDtos.SupportTicketResponse(
                t.getId(),
                t.getTicketNumber(),
                t.getCategory(),
                t.getSubject(),
                t.getDescription(),
                t.getPriority(),
                t.getStatus(),
                t.getResolutionNotes(),
                t.getCreatedAt()
        );
    }
}
