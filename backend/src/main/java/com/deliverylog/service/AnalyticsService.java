package com.deliverylog.service;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.Earning;
import com.deliverylog.entity.Order;
import com.deliverylog.entity.Shift;
import com.deliverylog.entity.WalletTransaction;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.entity.enums.ShiftStatus;
import com.deliverylog.entity.enums.TimingStatus;
import com.deliverylog.repository.EarningRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.ShiftRepository;
import com.deliverylog.repository.WalletTransactionRepository;
import com.deliverylog.util.InputValidationUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Computes bounded partner/fleet analytics and generates formula-safe CSV exports across V2 domains. */
@Service
public class AnalyticsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MM-dd");

    private final OrderRepository orderRepository;
    private final EarningRepository earningRepository;
    private final ShiftRepository shiftRepository;
    private final WalletTransactionRepository walletTransactionRepository;

    public AnalyticsService(
            OrderRepository orderRepository,
            EarningRepository earningRepository,
            ShiftRepository shiftRepository,
            WalletTransactionRepository walletTransactionRepository) {
        this.orderRepository = orderRepository;
        this.earningRepository = earningRepository;
        this.shiftRepository = shiftRepository;
        this.walletTransactionRepository = walletTransactionRepository;
    }

    @Transactional(readOnly = true)
    public V2Dtos.PeriodAnalyticsResponse getPartnerAnalytics(Long partnerId, String period) {
        DateWindow window = resolveWindow(period);
        List<Order> orders = orderRepository.findByAssignedPartnerIdAndCreatedAtBetweenOrderByCreatedAtAsc(
                partnerId, window.fromDate().atStartOfDay(), window.toDate().plusDays(1).atStartOfDay());
        List<Earning> earnings = earningRepository.findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtAsc(
                partnerId, window.fromDate().atStartOfDay(), window.toDate().plusDays(1).atStartOfDay());
        int workedMinutes = shiftRepository.findByPartnerIdOrderByScheduledStartDesc(partnerId).stream()
                .filter(s -> s.getStatus() == ShiftStatus.COMPLETED
                        && s.getActualEnd() != null
                        && !s.getActualEnd().toLocalDate().isBefore(window.fromDate()))
                .mapToInt(s -> s.getWorkingMinutes() != null ? s.getWorkingMinutes() : 0)
                .sum();

        return buildAnalytics("PARTNER", window, orders, earnings, workedMinutes);
    }

    @Transactional(readOnly = true)
    public V2Dtos.PeriodAnalyticsResponse getFleetAnalytics(String period) {
        DateWindow window = resolveWindow(period);
        LocalDateTime from = window.fromDate().atStartOfDay();
        LocalDateTime to = window.toDate().plusDays(1).atStartOfDay();
        List<Order> orders = orderRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(from, to);
        List<Earning> earnings = earningRepository.findAll().stream()
                .filter(e -> e.getEarnedAt() != null && !e.getEarnedAt().isBefore(from) && e.getEarnedAt().isBefore(to))
                .toList();
        return buildAnalytics("FLEET", window, orders, earnings, 0);
    }

    @Transactional(readOnly = true)
    public String exportOrderHistoryCsv(Long partnerId, String statusFilter, String query) {
        Set<OrderStatus> statuses = OrderService.HISTORY_STATUSES;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            statuses = EnumSet.of(OrderStatus.valueOf(statusFilter.trim().toUpperCase()));
        }
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<Order> page = orderRepository.searchHistory(partnerId, statuses, null, qPattern, PageRequest.of(0, 500));

        StringBuilder sb = new StringBuilder();
        sb.append("OrderCode,Platform,Pickup,Dropoff,Customer,Status,TimingStatus,EstimatedEarnings,CompletedAt\n");
        for (Order o : page.getContent()) {
            sb.append(InputValidationUtil.csvSafeCell(o.getOrderCode()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getPlatform().name()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getPickupName()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getDropoffAddress()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getCustomerName()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getStatus().name()))
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getTimingStatus() != null ? o.getTimingStatus().name() : ""))
                    .append(',').append(o.getEstimatedEarnings())
                    .append(',').append(InputValidationUtil.csvSafeCell(o.getCompletedAt() != null ? o.getCompletedAt().toString() : ""))
                    .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportWalletTransactionsCsv(Long partnerId, LocalDate from, LocalDate to, String query) {
        LocalDateTime fromDt = from != null ? from.atStartOfDay() : null;
        LocalDateTime toDt = to != null ? to.plusDays(1).atStartOfDay() : null;
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<WalletTransaction> page = walletTransactionRepository.searchTransactions(
                partnerId, fromDt, toDt, qPattern, PageRequest.of(0, 500));

        StringBuilder sb = new StringBuilder();
        sb.append("TxReference,Type,Direction,Amount,BalanceAfter,Status,Destination,Description,OccurredAt\n");
        for (WalletTransaction t : page.getContent()) {
            sb.append(InputValidationUtil.csvSafeCell(t.getTxReference()))
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getTxType()))
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getDirection()))
                    .append(',').append(t.getAmount())
                    .append(',').append(t.getBalanceAfter())
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getStatus()))
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getDestination()))
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getDescription()))
                    .append(',').append(InputValidationUtil.csvSafeCell(t.getOccurredAt().toString()))
                    .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportFleetOperationsCsv(String period) {
        V2Dtos.PeriodAnalyticsResponse fleet = getFleetAnalytics(period);
        StringBuilder sb = new StringBuilder();
        sb.append("DateLabel,DeliveredCount,CancelledOrRejectedCount,Earnings\n");
        for (V2Dtos.AnalyticsSeriesPoint pt : fleet.series()) {
            sb.append(InputValidationUtil.csvSafeCell(pt.label()))
                    .append(',').append(pt.deliveredCount())
                    .append(',').append(pt.cancelledOrRejectedCount())
                    .append(',').append(pt.earnings())
                    .append('\n');
        }
        return sb.toString();
    }

    private V2Dtos.PeriodAnalyticsResponse buildAnalytics(
            String scope, DateWindow window, List<Order> orders, List<Earning> earnings, int workedMinutes) {
        long delivered = orders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        long cancelled = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.CANCELLED || o.getStatus() == OrderStatus.REJECTED)
                .count();
        long finishedTotal = delivered + cancelled;
        double completionPct = finishedTotal == 0 ? 100.0 : roundOneDecimal((delivered * 100.0) / finishedTotal);
        double cancellationPct = finishedTotal == 0 ? 0.0 : roundOneDecimal((cancelled * 100.0) / finishedTotal);

        long onTime = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED
                        && (o.getTimingStatus() == TimingStatus.ON_TIME || o.getTimingStatus() == TimingStatus.BEFORE_TIME))
                .count();
        double onTimePct = delivered == 0 ? 100.0 : roundOneDecimal((onTime * 100.0) / delivered);

        BigDecimal totalEarnings = earnings.stream()
                .map(Earning::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgOrder = delivered == 0
                ? BigDecimal.ZERO
                : totalEarnings.divide(BigDecimal.valueOf(delivered), 2, RoundingMode.HALF_UP);

        Map<LocalDate, DayAccumulator> buckets = new LinkedHashMap<>();
        for (LocalDate d = window.fromDate(); !d.isAfter(window.toDate()); d = d.plusDays(1)) {
            buckets.put(d, new DayAccumulator());
        }
        Map<PlatformName, PlatformAccumulator> platformMap = new EnumMap<>(PlatformName.class);
        for (PlatformName p : PlatformName.values()) {
            platformMap.put(p, new PlatformAccumulator());
        }

        for (Order o : orders) {
            LocalDate d = (o.getCompletedAt() != null ? o.getCompletedAt() : o.getCreatedAt()).toLocalDate();
            DayAccumulator acc = buckets.get(d);
            if (acc != null) {
                if (o.getStatus() == OrderStatus.DELIVERED) {
                    acc.delivered++;
                } else if (o.getStatus() == OrderStatus.CANCELLED || o.getStatus() == OrderStatus.REJECTED) {
                    acc.cancelled++;
                }
            }
            if (o.getStatus() == OrderStatus.DELIVERED) {
                platformMap.get(o.getPlatform()).orders++;
            }
        }
        for (Earning e : earnings) {
            LocalDate d = e.getEarnedAt().toLocalDate();
            DayAccumulator acc = buckets.get(d);
            if (acc != null) {
                acc.earnings = acc.earnings.add(e.getTotalAmount());
            }
            if (e.getOrder() != null) {
                PlatformAccumulator pa = platformMap.get(e.getOrder().getPlatform());
                pa.earnings = pa.earnings.add(e.getTotalAmount());
            }
        }

        List<V2Dtos.AnalyticsSeriesPoint> series = new ArrayList<>();
        for (Map.Entry<LocalDate, DayAccumulator> entry : buckets.entrySet()) {
            DayAccumulator acc = entry.getValue();
            series.add(new V2Dtos.AnalyticsSeriesPoint(
                    entry.getKey().format(DATE_FMT), acc.delivered, acc.cancelled, acc.earnings));
        }

        List<V2Dtos.PlatformMetricPoint> platforms = platformMap.entrySet().stream()
                .map(e -> new V2Dtos.PlatformMetricPoint(e.getKey(), e.getValue().orders, e.getValue().earnings))
                .toList();

        return new V2Dtos.PeriodAnalyticsResponse(
                scope,
                window.period(),
                window.fromDate(),
                window.toDate(),
                orders.size(),
                delivered,
                cancelled,
                completionPct,
                onTimePct,
                cancellationPct,
                totalEarnings,
                avgOrder,
                roundOneDecimal(workedMinutes / 60.0),
                series,
                platforms);
    }

    private DateWindow resolveWindow(String raw) {
        LocalDate today = LocalDate.now();
        String norm = raw == null ? "WEEKLY" : raw.trim().toUpperCase();
        return switch (norm) {
            case "DAILY", "TODAY" -> new DateWindow("DAILY", today, today);
            case "MONTHLY", "MONTH" -> new DateWindow("MONTHLY", today.minusDays(29), today);
            default -> new DateWindow("WEEKLY", today.minusDays(6), today);
        };
    }

    private double roundOneDecimal(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private record DateWindow(String period, LocalDate fromDate, LocalDate toDate) {}

    private static class DayAccumulator {
        long delivered = 0;
        long cancelled = 0;
        BigDecimal earnings = BigDecimal.ZERO;
    }

    private static class PlatformAccumulator {
        long orders = 0;
        BigDecimal earnings = BigDecimal.ZERO;
    }
}
