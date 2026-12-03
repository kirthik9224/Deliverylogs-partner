package com.deliverylog.service;

import com.deliverylog.dto.DashboardDtos;
import com.deliverylog.dto.OrderDtos;
import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.WalletAccount;
import com.deliverylog.entity.enums.AssignmentStatus;
import com.deliverylog.entity.enums.ComplaintStage;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.ComplaintRepository;
import com.deliverylog.repository.EarningRepository;
import com.deliverylog.repository.NotificationRepository;
import com.deliverylog.repository.OrderAssignmentRepository;
import com.deliverylog.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final OrderAssignmentRepository assignmentRepository;
    private final OrderRepository orderRepository;
    private final EarningRepository earningRepository;
    private final NotificationRepository notificationRepository;
    private final ComplaintRepository complaintRepository;
    private final WalletService walletService;
    private final OrderService orderService;
    private final ShiftService shiftService;
    private final DeliveryLogMapper mapper;

    public DashboardService(
            OrderAssignmentRepository assignmentRepository,
            OrderRepository orderRepository,
            EarningRepository earningRepository,
            NotificationRepository notificationRepository,
            ComplaintRepository complaintRepository,
            WalletService walletService,
            OrderService orderService,
            ShiftService shiftService,
            DeliveryLogMapper mapper) {
        this.assignmentRepository = assignmentRepository;
        this.orderRepository = orderRepository;
        this.earningRepository = earningRepository;
        this.notificationRepository = notificationRepository;
        this.complaintRepository = complaintRepository;
        this.walletService = walletService;
        this.orderService = orderService;
        this.shiftService = shiftService;
        this.mapper = mapper;
    }

    @Transactional
    public DashboardDtos.DashboardSummaryResponse getSummary(DeliveryPartner partner) {
        long newAssignments = assignmentRepository.countByPartnerIdAndAssignmentStatus(
                partner.getId(), AssignmentStatus.PENDING);
        long activeDeliveries = orderRepository.countByAssignedPartnerIdAndStatusIn(
                partner.getId(), OrderService.ACTIVE_STATUSES);
        long completedDeliveries = orderRepository.countByAssignedPartnerIdAndStatus(
                partner.getId(), OrderStatus.DELIVERED);

        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfWeek = today.minusDays(6).atStartOfDay();

        BigDecimal todaysEarnings = earningRepository.sumTotalSince(partner.getId(), startOfToday);
        BigDecimal weeklyEarnings = earningRepository.sumTotalSince(partner.getId(), startOfWeek);
        WalletAccount wallet = walletService.getOrCreateWallet(partner);
        long escalatedComplaints = complaintRepository.countByPartnerIdAndWorkflowStageIn(
                partner.getId(),
                EnumSet.of(ComplaintStage.ESCALATED_TO_PARTNER, ComplaintStage.PARTNER_IN_PROGRESS));
        long unreadNotifications = notificationRepository.countByUserIdAndIsReadFalse(partner.getUser().getId());

        PartnerDtos.ShiftResponse activeShift = shiftService.getActiveShift(partner.getId());
        List<OrderDtos.OrderResponse> recentAssignments = orderService.getPendingAssignments(partner.getId());
        List<OrderDtos.OrderResponse> activeOrders = orderService.getActiveOrders(partner.getId());

        return new DashboardDtos.DashboardSummaryResponse(
                mapper.toProfileResponse(partner),
                newAssignments,
                activeDeliveries,
                completedDeliveries,
                todaysEarnings,
                weeklyEarnings,
                wallet.getAvailableBalance(),
                escalatedComplaints,
                unreadNotifications,
                activeShift,
                recentAssignments,
                activeOrders
        );
    }
}
