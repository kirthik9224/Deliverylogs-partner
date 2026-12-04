package com.deliverylog.service;

import com.deliverylog.dto.OrderDtos;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.*;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.*;
import com.deliverylog.util.InputValidationUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    public static final Set<OrderStatus> ACTIVE_STATUSES = EnumSet.of(
            OrderStatus.ACCEPTED,
            OrderStatus.NAVIGATING_TO_PICKUP,
            OrderStatus.ARRIVED_AT_PICKUP,
            OrderStatus.PICKUP_CONFIRMED,
            OrderStatus.IN_TRANSIT,
            OrderStatus.ARRIVED_AT_DROPOFF);

    public static final Set<OrderStatus> HISTORY_STATUSES = EnumSet.of(
            OrderStatus.DELIVERED,
            OrderStatus.REJECTED,
            OrderStatus.CANCELLED);

    private final OrderRepository orderRepository;
    private final OrderAssignmentRepository assignmentRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final RejectionReasonRepository rejectionReasonRepository;
    private final DeliveryProofRepository deliveryProofRepository;
    private final DeliveryLocationRepository deliveryLocationRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final EarningRepository earningRepository;
    private final OrderReviewRepository reviewRepository;
    private final WalletService walletService;
    private final OrderStateMachine stateMachine;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final RealtimeEventService realtimeEventService;
    private final DeliveryLogMapper mapper;

    public OrderService(
            OrderRepository orderRepository,
            OrderAssignmentRepository assignmentRepository,
            OrderStatusHistoryRepository statusHistoryRepository,
            RejectionReasonRepository rejectionReasonRepository,
            DeliveryProofRepository deliveryProofRepository,
            DeliveryLocationRepository deliveryLocationRepository,
            DeliveryPartnerRepository partnerRepository,
            EarningRepository earningRepository,
            OrderReviewRepository reviewRepository,
            WalletService walletService,
            OrderStateMachine stateMachine,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            RealtimeEventService realtimeEventService,
            DeliveryLogMapper mapper) {
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.rejectionReasonRepository = rejectionReasonRepository;
        this.deliveryProofRepository = deliveryProofRepository;
        this.deliveryLocationRepository = deliveryLocationRepository;
        this.partnerRepository = partnerRepository;
        this.earningRepository = earningRepository;
        this.reviewRepository = reviewRepository;
        this.walletService = walletService;
        this.stateMachine = stateMachine;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.realtimeEventService = realtimeEventService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.OrderResponse> getPendingAssignments(Long partnerId) {
        List<OrderAssignment> assignments = assignmentRepository
                .findByPartnerIdAndAssignmentStatusOrderByAssignedAtDesc(partnerId, AssignmentStatus.PENDING);
        List<Order> pendingOrders = assignments.stream()
                .map(OrderAssignment::getOrder)
                .filter(o -> o.getStatus() == OrderStatus.ASSIGNED)
                .toList();
        return enrichOrders(pendingOrders);
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.OrderResponse> getActiveOrders(Long partnerId) {
        return enrichOrders(orderRepository.findByAssignedPartnerIdAndStatusInOrderByCreatedAtDesc(partnerId, ACTIVE_STATUSES));
    }

    @Transactional(readOnly = true)
    public OrderDtos.PagedOrdersResponse getOrderHistory(
            Long partnerId, String statusFilter, String timingFilter, String query, int page, int size) {
        Set<OrderStatus> statuses = HISTORY_STATUSES;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            try {
                OrderStatus parsed = OrderStatus.valueOf(statusFilter.trim().toUpperCase());
                if (HISTORY_STATUSES.contains(parsed)) {
                    statuses = EnumSet.of(parsed);
                }
            } catch (IllegalArgumentException ignored) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported history status filter: " + statusFilter);
            }
        }
        TimingStatus timing = null;
        if (timingFilter != null && !timingFilter.isBlank() && !"ALL".equalsIgnoreCase(timingFilter)) {
            try {
                timing = TimingStatus.valueOf(timingFilter.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported timing filter: " + timingFilter);
            }
        }
        String qPattern = (query != null && !query.isBlank())
                ? "%" + query.trim().toLowerCase() + "%"
                : null;
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Order> result = orderRepository.searchHistory(partnerId, statuses, timing, qPattern, pageable);
        List<OrderDtos.OrderResponse> content = enrichOrders(result.getContent());
        return new OrderDtos.PagedOrdersResponse(
                content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public OrderDtos.OrderResponse getOrder(Long partnerId, Long orderId) {
        Order order = getAuthorizedOrder(partnerId, orderId);
        return enrichOrder(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.RejectionReasonResponse> getRejectionReasons() {
        return rejectionReasonRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(r -> new OrderDtos.RejectionReasonResponse(r.getId(), r.getCode(), r.getLabel(), r.getDescription()))
                .toList();
    }

    @Transactional
    public OrderDtos.OrderResponse acceptOrder(DeliveryPartner partner, Long orderId) {
        Order order = getAuthorizedOrder(partner.getId(), orderId);
        stateMachine.validateTransition(order.getStatus(), OrderStatus.ACCEPTED);

        OrderAssignment assignment = assignmentRepository.findByOrderIdAndPartnerId(orderId, partner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order assignment not found for partner"));

        LocalDateTime now = LocalDateTime.now();
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.ACCEPTED);
        order.setAssignedPartner(partner);
        order.setAcceptedAt(now);
        order.setExpectedDeliveryAt(now.plusMinutes(order.getEstimatedDurationMin() != null ? order.getEstimatedDurationMin() : 20));
        orderRepository.save(order);

        assignment.setAssignmentStatus(AssignmentStatus.ACCEPTED);
        assignment.setRespondedAt(now);
        assignmentRepository.save(assignment);

        partner.setAvailabilityStatus(AvailabilityStatus.ON_DELIVERY);
        partnerRepository.save(partner);

        recordHistory(order, partner.getUser(), previous, OrderStatus.ACCEPTED, "Partner accepted delivery assignment");
        seedInitialLocation(order, partner);

        notificationService.createNotification(
                partner.getUser(),
                order,
                NotificationCategory.ORDER_ACCEPTED,
                "Order " + order.getOrderCode() + " Accepted",
                "Navigate to " + order.getPickupName() + " to pick up this " + order.getPlatform() + " order.");

        activityLogService.recordPartnerActivity(
                partner, "ORDER_ACCEPTED", order.getId(),
                "Accepted " + order.getOrderCode(),
                "Accepted delivery from " + order.getPickupName() + ".");
        publishOrderEvent(partner, order);

        return enrichOrder(order);
    }

    @Transactional
    public OrderDtos.OrderResponse rejectOrder(
            DeliveryPartner partner, Long orderId, OrderDtos.RejectOrderRequest request) {
        Order order = getAuthorizedOrder(partner.getId(), orderId);
        stateMachine.validateTransition(order.getStatus(), OrderStatus.REJECTED);

        RejectionReason reason = rejectionReasonRepository.findById(request.rejectionReasonId())
                .orElseThrow(() -> new ResourceNotFoundException("Rejection reason not found"));

        OrderAssignment assignment = assignmentRepository.findByOrderIdAndPartnerId(orderId, partner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order assignment not found for partner"));

        LocalDateTime now = LocalDateTime.now();
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.REJECTED);
        orderRepository.save(order);

        assignment.setAssignmentStatus(AssignmentStatus.REJECTED);
        assignment.setRejectionReason(reason);
        assignment.setRejectionNotes(request.notes());
        assignment.setRespondedAt(now);
        assignmentRepository.save(assignment);

        String note = "Rejected: " + reason.getLabel()
                + (request.notes() != null && !request.notes().isBlank() ? " (" + request.notes().trim() + ")" : "");
        recordHistory(order, partner.getUser(), previous, OrderStatus.REJECTED, note);

        notificationService.createNotification(
                partner.getUser(),
                order,
                NotificationCategory.DELIVERY_UPDATE,
                "Assignment Rejected (" + order.getOrderCode() + ")",
                "You declined order " + order.getOrderCode() + " due to: " + reason.getLabel() + ".");

        activityLogService.recordPartnerActivity(
                partner, "ORDER_REJECTED", order.getId(),
                "Rejected " + order.getOrderCode(),
                note);
        publishOrderEvent(partner, order);

        return enrichOrder(order);
    }

    @Transactional
    public OrderDtos.OrderStatusUpdateResponse updateOrderStatus(
            DeliveryPartner partner, Long orderId, OrderDtos.UpdateOrderStatusRequest request) {
        Order order = getAuthorizedOrder(partner.getId(), orderId);
        OrderStatus current = order.getStatus();
        OrderStatus target = request.targetStatus();

        stateMachine.validateTransition(current, target);

        LocalDateTime now = LocalDateTime.now();
        if (target == OrderStatus.PICKUP_CONFIRMED) {
            order.setPickedUpAt(now);
        }

        OrderDtos.OrderCompletionResponse completion = null;
        if (target == OrderStatus.DELIVERED) {
            completion = handleDeliveryCompletion(partner, order, request, now);
        } else {
            order.setStatus(target);
            orderRepository.save(order);
            String historyNote = request.note() != null && !request.note().isBlank()
                    ? request.note().trim() : defaultStatusNote(target);
            recordHistory(order, partner.getUser(), current, target, historyNote);
            updateDemoWaypointForStatus(order, partner, target);

            if (target == OrderStatus.CANCELLED) {
                restorePartnerAvailabilityIfIdle(partner);
                activityLogService.recordPartnerActivity(
                        partner,
                        "ORDER_CANCELLED",
                        order.getId(),
                        "Cancelled " + order.getOrderCode(),
                        historyNote);
                publishOrderEvent(partner, order);
            }

            notificationService.createNotification(
                    partner.getUser(),
                    order,
                    NotificationCategory.DELIVERY_UPDATE,
                    "Order " + order.getOrderCode() + " – " + formatStatusLabel(target),
                    defaultStatusNote(target));
        }

        OrderDtos.OrderResponse enriched = enrichOrder(order);
        if (completion != null) {
            completion = new OrderDtos.OrderCompletionResponse(
                    enriched,
                    completion.baseAmount(),
                    completion.incentiveAmount(),
                    completion.bonusAmount(),
                    completion.totalEarned(),
                    completion.completedAt());
        }
        return new OrderDtos.OrderStatusUpdateResponse(enriched, completion);
    }

    private OrderDtos.OrderCompletionResponse handleDeliveryCompletion(
            DeliveryPartner partner,
            Order order,
            OrderDtos.UpdateOrderStatusRequest request,
            LocalDateTime now) {
        if (Boolean.TRUE.equals(order.getProofRequired())) {
            boolean hasCode = request.customerConfirmationCode() != null && !request.customerConfirmationCode().isBlank();
            boolean hasPhoto = request.imageDataUrl() != null && !request.imageDataUrl().isBlank();
            boolean hasRecipient = request.recipientName() != null && !request.recipientName().isBlank();
            if (!hasCode && !hasPhoto && !hasRecipient) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Delivery proof (photo, recipient name, or confirmation code) is required to complete this order");
            }
        }

        DeliveryProof proof = deliveryProofRepository.findByOrderId(order.getId()).orElseGet(DeliveryProof::new);
        proof.setOrder(order);
        proof.setPartner(partner);
        proof.setProofType(request.proofType() != null && !request.proofType().isBlank()
                ? request.proofType().trim() : "PHOTO_AND_CONFIRMATION");
        proof.setImageDataUrl(InputValidationUtil.validateAndNormalizeImageDataUrl(request.imageDataUrl()));
        proof.setCustomerConfirmationCode(request.customerConfirmationCode());
        proof.setRecipientName(request.recipientName() != null && !request.recipientName().isBlank()
                ? request.recipientName().trim() : order.getCustomerName());
        proof.setNotes(request.proofNotes());
        proof.setSubmittedAt(now);
        deliveryProofRepository.save(proof);

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.DELIVERED);
        order.setCompletedAt(now);

        LocalDateTime expected = order.getExpectedDeliveryAt() != null
                ? order.getExpectedDeliveryAt()
                : (order.getAcceptedAt() != null
                        ? order.getAcceptedAt().plusMinutes(order.getEstimatedDurationMin())
                        : now);
        order.setExpectedDeliveryAt(expected);
        long diffMin = java.time.Duration.between(now, expected).toMinutes(); // positive = early, negative = late
        order.setTimingVarianceMin((int) diffMin);
        if (diffMin > 2) {
            order.setTimingStatus(TimingStatus.BEFORE_TIME);
        } else if (diffMin >= -2) {
            order.setTimingStatus(TimingStatus.ON_TIME);
        } else {
            order.setTimingStatus(TimingStatus.AFTER_TIME);
        }
        orderRepository.save(order);

        recordHistory(order, partner.getUser(), previous, OrderStatus.DELIVERED,
                "Order delivered (" + order.getTimingStatus().name() + ") and confirmed by " + proof.getRecipientName());
        updateDemoWaypointForStatus(order, partner, OrderStatus.DELIVERED);

        partner.setTotalCompletedDeliveries(partner.getTotalCompletedDeliveries() + 1);
        restorePartnerAvailabilityIfIdle(partner);
        partnerRepository.save(partner);

        BigDecimal base = order.getEstimatedEarnings();
        BigDecimal incentive = order.getEstimatedDistanceKm().compareTo(new BigDecimal("4.00")) >= 0
                ? new BigDecimal("15.00") : new BigDecimal("10.00");
        BigDecimal timingBonus = order.getTimingStatus() == TimingStatus.BEFORE_TIME
                ? new BigDecimal("15.00")
                : (order.getTimingStatus() == TimingStatus.ON_TIME ? new BigDecimal("10.00") : BigDecimal.ZERO);
        BigDecimal itemBonus = order.getItemCount() >= 4 ? new BigDecimal("10.00") : BigDecimal.ZERO;
        BigDecimal bonus = itemBonus.add(timingBonus);
        BigDecimal total = base.add(incentive).add(bonus);

        Earning earning = new Earning();
        earning.setPartner(partner);
        earning.setOrder(order);
        earning.setEarningType(EarningType.DELIVERY_FEE);
        earning.setBaseAmount(base);
        earning.setIncentiveAmount(incentive);
        earning.setBonusAmount(bonus);
        earning.setTotalAmount(total);
        earning.setEarnedAt(now);
        earning.setDescription(order.getPlatform() + " delivery " + order.getOrderCode() + " (" + order.getTimingStatus() + ")");
        earningRepository.save(earning);

        walletService.creditOrderEarning(partner, order, total,
                order.getPlatform() + " order " + order.getOrderCode() + " (" + order.getTimingStatus() + ")");

        notificationService.createNotification(
                partner.getUser(),
                order,
                NotificationCategory.PAYMENT,
                "Earnings Confirmed: ₹" + total.stripTrailingZeros().toPlainString(),
                "Delivery " + order.getOrderCode() + " completed. Base ₹" + base + " + Incentives/Bonus ₹" + incentive.add(bonus) + " credited.");

        activityLogService.recordPartnerActivity(
                partner, "ORDER_DELIVERED", order.getId(),
                "Delivered " + order.getOrderCode(),
                "Earned ₹" + total.stripTrailingZeros().toPlainString() + " (" + order.getTimingStatus().name() + ").");
        publishOrderEvent(partner, order);

        return new OrderDtos.OrderCompletionResponse(null, base, incentive, bonus, total, now);
    }

    private void publishOrderEvent(DeliveryPartner partner, Order order) {
        Map<String, Object> payload = Map.of(
                "orderId", order.getId(),
                "orderCode", order.getOrderCode(),
                "status", order.getStatus().name());
        realtimeEventService.publishToUser(partner.getUser().getId(), "ORDER_UPDATE", payload);
        realtimeEventService.publishToAdmins("ORDER_UPDATE", payload);
    }

    private void restorePartnerAvailabilityIfIdle(DeliveryPartner partner) {
        long remainingActive = orderRepository.countByAssignedPartnerIdAndStatusIn(partner.getId(), ACTIVE_STATUSES);
        if (remainingActive == 0) {
            partner.setAvailabilityStatus(AvailabilityStatus.ONLINE);
            partnerRepository.save(partner);
        }
    }

    private Order getAuthorizedOrder(Long partnerId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        boolean isAssignedPartner = order.getAssignedPartner() != null
                && order.getAssignedPartner().getId().equals(partnerId);
        boolean hasAssignment = assignmentRepository.findByOrderIdAndPartnerId(orderId, partnerId).isPresent();
        if (!isAssignedPartner && !hasAssignment) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this order");
        }
        return order;
    }

    private void recordHistory(Order order, User actor, OrderStatus from, OrderStatus to, String note) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setChangedByUser(actor);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setNote(note);
        history.setChangedAt(LocalDateTime.now());
        statusHistoryRepository.save(history);
    }

    private void seedInitialLocation(Order order, DeliveryPartner partner) {
        if (deliveryLocationRepository.findTopByOrderIdOrderByRecordedAtDesc(order.getId()).isEmpty()) {
            DeliveryLocation loc = new DeliveryLocation();
            loc.setOrder(order);
            loc.setPartner(partner);
            loc.setLatitude(order.getPickupLat().subtract(new BigDecimal("0.0085000")));
            loc.setLongitude(order.getPickupLng().subtract(new BigDecimal("0.0065000")));
            loc.setSourceMode("DEMO");
            loc.setSpeedKmh(new BigDecimal("24.00"));
            loc.setRecordedAt(LocalDateTime.now());
            deliveryLocationRepository.save(loc);
        }
    }

    private void updateDemoWaypointForStatus(Order order, DeliveryPartner partner, OrderStatus target) {
        BigDecimal lat;
        BigDecimal lng;
        switch (target) {
            case NAVIGATING_TO_PICKUP -> {
                lat = order.getPickupLat().subtract(new BigDecimal("0.0040000"));
                lng = order.getPickupLng().subtract(new BigDecimal("0.0030000"));
            }
            case ARRIVED_AT_PICKUP, PICKUP_CONFIRMED -> {
                lat = order.getPickupLat();
                lng = order.getPickupLng();
            }
            case IN_TRANSIT -> {
                lat = order.getPickupLat().add(order.getDropoffLat()).divide(new BigDecimal("2"), 7, java.math.RoundingMode.HALF_UP);
                lng = order.getPickupLng().add(order.getDropoffLng()).divide(new BigDecimal("2"), 7, java.math.RoundingMode.HALF_UP);
            }
            case ARRIVED_AT_DROPOFF, DELIVERED -> {
                lat = order.getDropoffLat();
                lng = order.getDropoffLng();
            }
            default -> {
                return;
            }
        }
        DeliveryLocation loc = new DeliveryLocation();
        loc.setOrder(order);
        loc.setPartner(partner);
        loc.setLatitude(lat);
        loc.setLongitude(lng);
        loc.setSourceMode("DEMO");
        loc.setSpeedKmh(target == OrderStatus.ARRIVED_AT_PICKUP || target == OrderStatus.ARRIVED_AT_DROPOFF || target == OrderStatus.DELIVERED
                ? BigDecimal.ZERO : new BigDecimal("28.50"));
        loc.setRecordedAt(LocalDateTime.now());
        deliveryLocationRepository.save(loc);
    }

    private List<OrderDtos.OrderResponse> enrichOrders(List<Order> orders) {
        if (orders == null || orders.isEmpty()) {
            return List.of();
        }
        List<Long> ids = orders.stream().map(Order::getId).toList();
        Map<Long, List<OrderStatusHistory>> historiesByOrder = statusHistoryRepository
                .findByOrderIdInOrderByChangedAtAsc(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getOrder().getId()));
        Map<Long, DeliveryProof> proofsByOrder = deliveryProofRepository.findByOrderIdIn(ids).stream()
                .collect(Collectors.toMap(p -> p.getOrder().getId(), p -> p, (a, b) -> a));
        Map<Long, OrderReview> reviewsByOrder = reviewRepository.findByOrderIdIn(ids).stream()
                .collect(Collectors.toMap(r -> r.getOrder().getId(), r -> r, (a, b) -> a));

        return orders.stream()
                .map(order -> mapper.toOrderResponse(
                        order,
                        historiesByOrder.getOrDefault(order.getId(), Collections.emptyList()),
                        proofsByOrder.get(order.getId()),
                        reviewsByOrder.get(order.getId())))
                .toList();
    }

    private OrderDtos.OrderResponse enrichOrder(Order order) {
        List<OrderStatusHistory> history = statusHistoryRepository.findByOrderIdOrderByChangedAtAsc(order.getId());
        DeliveryProof proof = deliveryProofRepository.findByOrderId(order.getId()).orElse(null);
        OrderReview review = reviewRepository.findByOrderId(order.getId()).orElse(null);
        return mapper.toOrderResponse(order, history, proof, review);
    }

    private String defaultStatusNote(OrderStatus status) {
        return switch (status) {
            case NAVIGATING_TO_PICKUP -> "Partner started navigation to pickup location";
            case ARRIVED_AT_PICKUP -> "Partner arrived at pickup merchant";
            case PICKUP_CONFIRMED -> "Order parcel verified and picked up";
            case IN_TRANSIT -> "En route to customer drop-off address";
            case ARRIVED_AT_DROPOFF -> "Partner arrived at customer drop-off location";
            case DELIVERED -> "Order delivered to customer";
            case CANCELLED -> "Order cancelled";
            default -> "Status updated to " + status.name();
        };
    }

    private String formatStatusLabel(OrderStatus status) {
        return status.name().replace('_', ' ');
    }
}
