package com.deliverylog.service;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.OrderAssignment;
import com.deliverylog.entity.OrderStatusHistory;
import com.deliverylog.entity.PartnerAttendance;
import com.deliverylog.entity.Payout;
import com.deliverylog.entity.RefreshToken;
import com.deliverylog.entity.Shift;
import com.deliverylog.entity.User;
import com.deliverylog.entity.enums.AdherenceStatus;
import com.deliverylog.entity.enums.AssignmentStatus;
import com.deliverylog.entity.enums.AvailabilityStatus;
import com.deliverylog.entity.enums.ComplaintStage;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.PayoutStatus;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.entity.enums.TicketStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.repository.ComplaintRepository;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.repository.EarningRepository;
import com.deliverylog.repository.OrderAssignmentRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.OrderStatusHistoryRepository;
import com.deliverylog.repository.PartnerAttendanceRepository;
import com.deliverylog.repository.PayoutRepository;
import com.deliverylog.repository.RefreshTokenRepository;
import com.deliverylog.repository.ShiftRepository;
import com.deliverylog.repository.SupportTicketRepository;
import com.deliverylog.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operations administration service handling fleet overview, order dispatch, shift roster, partner status & audit logs. */
@Service
public class AdminOperationsService {

    private final DeliveryPartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderAssignmentRepository assignmentRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final EarningRepository earningRepository;
    private final ComplaintRepository complaintRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final ShiftRepository shiftRepository;
    private final PartnerAttendanceRepository attendanceRepository;
    private final PayoutRepository payoutRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ShiftService shiftService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final RealtimeEventService realtimeEventService;

    public AdminOperationsService(
            DeliveryPartnerRepository partnerRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderAssignmentRepository assignmentRepository,
            OrderStatusHistoryRepository statusHistoryRepository,
            EarningRepository earningRepository,
            ComplaintRepository complaintRepository,
            SupportTicketRepository supportTicketRepository,
            ShiftRepository shiftRepository,
            PartnerAttendanceRepository attendanceRepository,
            PayoutRepository payoutRepository,
            RefreshTokenRepository refreshTokenRepository,
            ShiftService shiftService,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            RealtimeEventService realtimeEventService) {
        this.partnerRepository = partnerRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.assignmentRepository = assignmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.earningRepository = earningRepository;
        this.complaintRepository = complaintRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.shiftRepository = shiftRepository;
        this.attendanceRepository = attendanceRepository;
        this.payoutRepository = payoutRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.shiftService = shiftService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional(readOnly = true)
    public V2Dtos.AdminOverviewResponse getOverview() {
        long totalPartners = partnerRepository.count();
        long online = partnerRepository.countByAvailabilityStatus(AvailabilityStatus.ONLINE);
        long onDelivery = partnerRepository.countByAvailabilityStatus(AvailabilityStatus.ON_DELIVERY);
        long offline = partnerRepository.countByAvailabilityStatus(AvailabilityStatus.OFFLINE);
        long pendingAssignments = orderRepository.countByStatus(OrderStatus.ASSIGNED);
        long activeOrders = orderRepository.countByStatusIn(OrderService.ACTIVE_STATUSES);
        long deliveredTotal = orderRepository.countByStatus(OrderStatus.DELIVERED);
        long escalatedComplaints = complaintRepository.countByWorkflowStageIn(
                EnumSet.of(ComplaintStage.CUSTOMER_RAISED, ComplaintStage.COMPANY_ANALYZING, ComplaintStage.ESCALATED_TO_PARTNER));
        long openTickets = supportTicketRepository.countByStatusIn(
                EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime now = LocalDateTime.now();
        BigDecimal rawFleetEarnings = earningRepository.sumTotalBetween(todayStart, now);
        BigDecimal todaysFleetEarnings = rawFleetEarnings != null ? rawFleetEarnings : BigDecimal.ZERO;

        return new V2Dtos.AdminOverviewResponse(
                totalPartners, online, onDelivery, offline, pendingAssignments,
                activeOrders, deliveredTotal, escalatedComplaints, openTickets, todaysFleetEarnings);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAdminOrdersResponse getOrders(String statusFilter, String query, int page, int size) {
        OrderStatus status = null;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            try {
                status = OrderStatus.valueOf(statusFilter.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported order status filter: " + statusFilter);
            }
        }
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<Order> result = orderRepository.searchAllOrders(status, qPattern, clampPage(page, size));
        List<V2Dtos.AdminOrderSummary> items = result.getContent().stream().map(this::toOrderSummary).toList();
        return new V2Dtos.PagedAdminOrdersResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public V2Dtos.AdminOrderSummary createOrder(User actor, V2Dtos.AdminCreateOrderRequest request) {
        Order order = new Order();
        String code = "DL-" + request.platform().name().substring(0, 3) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        order.setOrderCode(code);
        order.setPlatform(request.platform());
        order.setPickupName(request.pickupName().trim());
        order.setPickupAddress(request.pickupAddress().trim());
        order.setPickupLat(new BigDecimal("12.9716000"));
        order.setPickupLng(new BigDecimal("77.5946000"));
        order.setDropoffAddress(request.dropoffAddress().trim());
        order.setDropoffLat(new BigDecimal("12.9352000"));
        order.setDropoffLng(new BigDecimal("77.6245000"));
        order.setCustomerName(request.customerName().trim());
        order.setCustomerPhone(request.customerPhone().trim());
        order.setCustomerNotes(request.customerNotes() != null ? request.customerNotes().trim() : null);
        order.setOrderItemsSummary(request.orderItemsSummary().trim());
        order.setItemCount(request.itemCount() != null ? request.itemCount() : 1);
        order.setOrderValue(request.orderValue());
        order.setEstimatedDistanceKm(request.estimatedDistanceKm());
        order.setEstimatedDurationMin(request.estimatedDurationMin());
        order.setEstimatedEarnings(request.estimatedEarnings());
        order.setProofRequired(true);
        order.setStatus(OrderStatus.ASSIGNED);
        order = orderRepository.save(order);

        activityLogService.recordAdminAudit(
                actor, "CREATE_ORDER", "Order", order.getId(),
                "Created operational order " + order.getOrderCode() + " (" + order.getPlatform() + ").");

        if (request.assignPartnerId() != null) {
            return assignOrder(actor, order.getId(), new V2Dtos.AssignOrderRequest(request.assignPartnerId(), "Initial operations dispatch"));
        }
        return toOrderSummary(order);
    }

    @Transactional
    public V2Dtos.AdminOrderSummary assignOrder(User actor, Long orderId, V2Dtos.AssignOrderRequest request) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.REJECTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot assign terminal order in status " + order.getStatus());
        }

        DeliveryPartner partner = partnerRepository.findById(request.partnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Target partner not found"));
        if (!Boolean.TRUE.equals(partner.getUser().getActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot dispatch order to a suspended partner account");
        }

        // Supersede older pending assignment rows for this order so only target partner sees it in pending queue
        List<OrderAssignment> existing = assignmentRepository.findByOrderId(orderId);
        for (OrderAssignment prev : existing) {
            if (prev.getAssignmentStatus() == AssignmentStatus.PENDING && !prev.getPartner().getId().equals(partner.getId())) {
                prev.setAssignmentStatus(AssignmentStatus.REJECTED);
                prev.setRejectionNotes("Reassigned by Operations");
                prev.setRespondedAt(LocalDateTime.now());
                assignmentRepository.save(prev);
            }
        }

        OrderAssignment assignment = assignmentRepository.findByOrderIdAndPartnerId(orderId, partner.getId())
                .orElseGet(OrderAssignment::new);
        assignment.setOrder(order);
        assignment.setPartner(partner);
        assignment.setAssignmentStatus(AssignmentStatus.PENDING);
        assignment.setRejectionReason(null);
        assignment.setRejectionNotes(null);
        assignment.setAssignedAt(LocalDateTime.now());
        assignment.setRespondedAt(null);
        assignmentRepository.save(assignment);

        OrderStatus prevStatus = order.getStatus();
        order.setAssignedPartner(partner);
        order.setStatus(OrderStatus.ASSIGNED);
        order = orderRepository.save(order);

        OrderStatusHistory hist = new OrderStatusHistory();
        hist.setOrder(order);
        hist.setChangedByUser(actor);
        hist.setFromStatus(prevStatus);
        hist.setToStatus(OrderStatus.ASSIGNED);
        hist.setNote(request.note() != null && !request.note().isBlank()
                ? request.note().trim() : "Dispatched by Operations to " + partner.getPartnerCode());
        hist.setChangedAt(LocalDateTime.now());
        statusHistoryRepository.save(hist);

        notificationService.createNotification(
                partner.getUser(),
                order,
                NotificationCategory.NEW_ORDER,
                "New Order Dispatched: " + order.getOrderCode(),
                "Operations assigned " + order.getPlatform() + " order from " + order.getPickupName() + ".");
        activityLogService.recordPartnerActivity(
                partner, "ORDER_DISPATCHED", order.getId(),
                "Order Dispatched (" + order.getOrderCode() + ")",
                "Assigned by Operations (" + partner.getPartnerCode() + ").");
        activityLogService.recordAdminAudit(
                actor, "ASSIGN_ORDER", "Order", order.getId(),
                "Dispatched order " + order.getOrderCode() + " to partner " + partner.getPartnerCode() + ".");
        realtimeEventService.publishToUser(
                partner.getUser().getId(),
                "ORDER_ASSIGNED",
                Map.of("orderId", order.getId(), "orderCode", order.getOrderCode(), "status", order.getStatus().name()));

        return toOrderSummary(order);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAdminPartnersResponse getPartners(String query, int page, int size) {
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<DeliveryPartner> result = partnerRepository.searchPartners(qPattern, clampPage(page, size));
        List<V2Dtos.AdminPartnerSummary> items = result.getContent().stream().map(this::toPartnerSummary).toList();
        return new V2Dtos.PagedAdminPartnersResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public V2Dtos.AdminPartnerSummary updatePartnerStatus(
            User actor, Long partnerId, V2Dtos.PartnerStatusRequest request) {
        DeliveryPartner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));
        User user = partner.getUser();
        if (user.getId().equals(actor.getId()) && !Boolean.TRUE.equals(request.active())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot suspend your own active admin account");
        }

        boolean active = Boolean.TRUE.equals(request.active());
        user.setActive(active);
        userRepository.save(user);

        if (!active) {
            partner.setAvailabilityStatus(AvailabilityStatus.OFFLINE);
            partnerRepository.save(partner);
            List<RefreshToken> activeTokens = refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId());
            for (RefreshToken rt : activeTokens) {
                rt.setRevoked(true);
            }
            refreshTokenRepository.saveAll(activeTokens);
        }

        String summary = (active ? "Activated " : "Suspended ") + "partner " + partner.getPartnerCode()
                + (request.reason() != null && !request.reason().isBlank() ? ": " + request.reason().trim() : ".");
        activityLogService.recordAdminAudit(
                actor, active ? "ACTIVATE_PARTNER" : "SUSPEND_PARTNER", "DeliveryPartner", partner.getId(), summary);
        activityLogService.recordPartnerActivity(
                partner, active ? "ACCOUNT_ACTIVATED" : "ACCOUNT_SUSPENDED", partner.getId(),
                active ? "Account Activated" : "Account Suspended", summary);

        return toPartnerSummary(partner);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAdminShiftsResponse getShifts(int page, int size) {
        Page<Shift> result = shiftRepository.findAllByOrderByScheduledStartDesc(clampPage(page, size));
        List<V2Dtos.AdminShiftSummary> items = result.getContent().stream()
                .map(s -> new V2Dtos.AdminShiftSummary(
                        s.getId(),
                        s.getPartner().getId(),
                        s.getPartner().getPartnerCode(),
                        s.getPartner().getUser().getFullName(),
                        s.getShiftTitle(),
                        s.getScheduledStart(),
                        s.getScheduledEnd(),
                        s.getActualStart(),
                        s.getActualEnd(),
                        s.getWorkingMinutes(),
                        s.getStatus(),
                        s.getNotes()))
                .toList();
        return new V2Dtos.PagedAdminShiftsResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public PartnerDtos.ShiftResponse createShift(User actor, V2Dtos.AdminCreateShiftRequest request) {
        DeliveryPartner partner = partnerRepository.findById(request.partnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));
        PartnerDtos.ShiftResponse created = shiftService.scheduleShift(
                partner,
                new PartnerDtos.ScheduleShiftRequest(
                        request.shiftTitle(), request.scheduledStart(), request.scheduledEnd(), request.notes()));

        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.SHIFT,
                "New Shift Scheduled",
                "Operations scheduled \"" + created.shiftTitle() + "\" starting " + created.scheduledStart() + ".");
        activityLogService.recordAdminAudit(
                actor, "CREATE_SHIFT", "Shift", created.id(),
                "Scheduled shift \"" + created.shiftTitle() + "\" for partner " + partner.getPartnerCode() + ".");
        realtimeEventService.publishToUser(
                partner.getUser().getId(),
                "SHIFT_SCHEDULED",
                Map.of("shiftId", created.id(), "shiftTitle", created.shiftTitle()));

        return created;
    }

    @Transactional
    public PartnerDtos.ShiftResponse cancelShift(User actor, Long shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift not found"));
        PartnerDtos.ShiftResponse cancelled = shiftService.cancelShift(shift.getPartner(), shiftId);
        activityLogService.recordAdminAudit(
                actor, "CANCEL_SHIFT", "Shift", shiftId,
                "Cancelled scheduled shift \"" + cancelled.shiftTitle() + "\" for " + shift.getPartner().getPartnerCode() + ".");
        return cancelled;
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAdminAttendanceResponse getAttendance(
            String adherenceFilter, String query, int page, int size) {
        AdherenceStatus adherence = null;
        if (adherenceFilter != null && !adherenceFilter.isBlank() && !"ALL".equalsIgnoreCase(adherenceFilter)) {
            try {
                adherence = AdherenceStatus.valueOf(adherenceFilter.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported adherence filter: " + adherenceFilter);
            }
        }
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<PartnerAttendance> result = attendanceRepository.searchAdminAttendance(
                adherence, qPattern, clampPage(page, size));
        List<V2Dtos.AdminAttendanceItem> items = result.getContent().stream()
                .map(a -> new V2Dtos.AdminAttendanceItem(
                        a.getId(),
                        a.getPartner().getId(),
                        a.getPartner().getPartnerCode(),
                        a.getPartner().getUser().getFullName(),
                        a.getShift() != null ? a.getShift().getId() : null,
                        a.getShift() != null ? a.getShift().getShiftTitle() : null,
                        a.getAttendanceDate(),
                        a.getCheckInAt(),
                        a.getCheckOutAt(),
                        a.getAdherenceStatus(),
                        a.getWorkedMinutes(),
                        a.getNotes()))
                .toList();
        return new V2Dtos.PagedAdminAttendanceResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public V2Dtos.PagedAdminPayoutsResponse getPayouts(String statusFilter, int page, int size) {
        PageRequest pageable = clampPage(page, size);
        Page<Payout> result;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            try {
                PayoutStatus status = PayoutStatus.valueOf(statusFilter.trim().toUpperCase());
                result = payoutRepository.findByPayoutStatusOrderByPeriodEndDescIdDesc(status, pageable);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported payout status filter: " + statusFilter);
            }
        } else {
            result = payoutRepository.findAllByOrderByPeriodEndDescIdDesc(pageable);
        }
        List<V2Dtos.AdminPayoutSummary> items = result.getContent().stream().map(this::toPayoutSummary).toList();
        return new V2Dtos.PagedAdminPayoutsResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public V2Dtos.AdminPayoutSummary createPayout(User actor, V2Dtos.AdminCreatePayoutRequest request) {
        if (request.periodEnd().isBefore(request.periodStart())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payout period end must be on or after period start");
        }
        DeliveryPartner partner = partnerRepository.findById(request.partnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));

        Payout payout = new Payout();
        payout.setPartner(partner);
        payout.setPayoutReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payout.setPeriodStart(request.periodStart());
        payout.setPeriodEnd(request.periodEnd());
        payout.setTotalAmount(request.totalAmount());
        payout.setPayoutStatus(PayoutStatus.PROCESSING);
        payout.setPaymentMethod(request.paymentMethod() != null && !request.paymentMethod().isBlank()
                ? request.paymentMethod().trim() : "UPI / Bank Transfer");
        payout = payoutRepository.save(payout);

        activityLogService.recordAdminAudit(
                actor, "CREATE_PAYOUT", "Payout", payout.getId(),
                "Created payout batch " + payout.getPayoutReference() + " (₹" + payout.getTotalAmount() + ") for " + partner.getPartnerCode() + ".");
        return toPayoutSummary(payout);
    }

    @Transactional
    public V2Dtos.AdminPayoutSummary settlePayout(User actor, Long payoutId) {
        Payout payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> new ResourceNotFoundException("Payout batch not found"));
        if (payout.getPayoutStatus() == PayoutStatus.PAID) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payout batch " + payout.getPayoutReference() + " is already PAID");
        }

        payout.setPayoutStatus(PayoutStatus.PAID);
        payout.setPaidAt(LocalDateTime.now());
        payout = payoutRepository.save(payout);

        DeliveryPartner partner = payout.getPartner();
        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.PAYMENT,
                "Weekly Payout Processed: " + payout.getPayoutReference(),
                "Payout " + payout.getPayoutReference() + " (₹" + payout.getTotalAmount() + ") settled via " + payout.getPaymentMethod() + ".");
        activityLogService.recordPartnerActivity(
                partner, "PAYOUT_SETTLED", payout.getId(),
                "Payout Settled (" + payout.getPayoutReference() + ")",
                "Settled ₹" + payout.getTotalAmount() + " via " + payout.getPaymentMethod() + ".");
        activityLogService.recordAdminAudit(
                actor, "SETTLE_PAYOUT", "Payout", payout.getId(),
                "Settled payout batch " + payout.getPayoutReference() + " (₹" + payout.getTotalAmount() + ") for " + partner.getPartnerCode() + ".");
        realtimeEventService.publishToUser(
                partner.getUser().getId(),
                "PAYOUT_SETTLED",
                Map.of("payoutId", payout.getId(), "payoutReference", payout.getPayoutReference(), "amount", payout.getTotalAmount()));

        return toPayoutSummary(payout);
    }

    private PageRequest clampPage(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
    }

    private V2Dtos.AdminPayoutSummary toPayoutSummary(Payout p) {
        return new V2Dtos.AdminPayoutSummary(
                p.getId(),
                p.getPartner().getId(),
                p.getPartner().getPartnerCode(),
                p.getPartner().getUser().getFullName(),
                p.getPayoutReference(),
                p.getPeriodStart(),
                p.getPeriodEnd(),
                p.getTotalAmount(),
                p.getPayoutStatus(),
                p.getPaymentMethod(),
                p.getPaidAt());
    }

    private V2Dtos.AdminOrderSummary toOrderSummary(Order o) {
        return new V2Dtos.AdminOrderSummary(
                o.getId(),
                o.getOrderCode(),
                o.getPlatform(),
                o.getPickupName(),
                o.getCustomerName(),
                o.getStatus(),
                o.getTimingStatus(),
                o.getEstimatedEarnings(),
                o.getAssignedPartner() != null ? o.getAssignedPartner().getId() : null,
                o.getAssignedPartner() != null ? o.getAssignedPartner().getPartnerCode() : null,
                o.getAssignedPartner() != null ? o.getAssignedPartner().getUser().getFullName() : null,
                o.getCreatedAt(),
                o.getCompletedAt());
    }

    private V2Dtos.AdminPartnerSummary toPartnerSummary(DeliveryPartner p) {
        User u = p.getUser();
        return new V2Dtos.AdminPartnerSummary(
                u.getId(),
                p.getId(),
                p.getPartnerCode(),
                u.getFullName(),
                u.getEmail(),
                u.getMobileNumber(),
                u.getRole().name(),
                Boolean.TRUE.equals(u.getActive()),
                p.getAvailabilityStatus(),
                p.getCity(),
                p.getDeliveryZone(),
                p.getVehicleType(),
                p.getVehicleNumber(),
                p.getRating(),
                p.getTotalCompletedDeliveries());
    }
}
