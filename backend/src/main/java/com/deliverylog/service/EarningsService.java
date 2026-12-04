package com.deliverylog.service;

import com.deliverylog.dto.EarningsDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Earning;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.EarningRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.PayoutRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EarningsService {

    private final EarningRepository earningRepository;
    private final PayoutRepository payoutRepository;
    private final OrderRepository orderRepository;
    private final DeliveryLogMapper mapper;

    public EarningsService(
            EarningRepository earningRepository,
            PayoutRepository payoutRepository,
            OrderRepository orderRepository,
            DeliveryLogMapper mapper) {
        this.earningRepository = earningRepository;
        this.payoutRepository = payoutRepository;
        this.orderRepository = orderRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public EarningsDtos.EarningsSummaryResponse getSummary(DeliveryPartner partner, String range) {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfWeek = today.minusDays(6).atStartOfDay();
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        BigDecimal todayTotal = earningRepository.sumTotalSince(partner.getId(), startOfToday);
        BigDecimal weekTotal = earningRepository.sumTotalSince(partner.getId(), startOfWeek);
        BigDecimal monthTotal = earningRepository.sumTotalSince(partner.getId(), startOfMonth);

        LocalDateTime rangeStart = resolveRangeStart(range, today);
        BigDecimal incentives = earningRepository.sumIncentivesSince(partner.getId(), rangeStart);
        BigDecimal bonuses = earningRepository.sumBonusesSince(partner.getId(), rangeStart);
        long completed = orderRepository.countByAssignedPartnerIdAndStatus(partner.getId(), OrderStatus.DELIVERED);

        List<Earning> chartRows = earningRepository.findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtAsc(
                partner.getId(), startOfWeek, now);

        Map<LocalDate, BigDecimal> dayAmounts = new LinkedHashMap<>();
        Map<LocalDate, Long> dayDeliveries = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dayAmounts.put(d, BigDecimal.ZERO);
            dayDeliveries.put(d, 0L);
        }
        for (Earning e : chartRows) {
            LocalDate d = e.getEarnedAt().toLocalDate();
            if (dayAmounts.containsKey(d)) {
                dayAmounts.put(d, dayAmounts.get(d).add(e.getTotalAmount()));
                dayDeliveries.put(d, dayDeliveries.get(d) + 1);
            }
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE");
        List<EarningsDtos.ChartPoint> chart = new ArrayList<>();
        for (LocalDate d : dayAmounts.keySet()) {
            chart.add(new EarningsDtos.ChartPoint(d.format(fmt), dayAmounts.get(d), dayDeliveries.get(d)));
        }

        return new EarningsDtos.EarningsSummaryResponse(
                todayTotal, weekTotal, monthTotal, incentives, bonuses, completed, chart);
    }

    @Transactional(readOnly = true)
    public EarningsDtos.PagedEarningsResponse getHistory(Long partnerId, String range, int page, int size) {
        LocalDateTime start = resolveRangeStart(range, LocalDate.now());
        LocalDateTime end = LocalDateTime.now().plusMinutes(1);
        Page<Earning> result = earningRepository.findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtDesc(
                partnerId, start, end, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<EarningsDtos.EarningItemResponse> items = result.getContent().stream()
                .map(mapper::toEarningItemResponse)
                .toList();
        return new EarningsDtos.PagedEarningsResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<EarningsDtos.PayoutResponse> getPayouts(Long partnerId) {
        return payoutRepository.findByPartnerIdOrderByPeriodEndDesc(partnerId).stream()
                .map(mapper::toPayoutResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public String exportStatementCsv(Long partnerId, String range) {
        LocalDateTime start = resolveRangeStart(range, LocalDate.now());
        LocalDateTime end = LocalDateTime.now().plusMinutes(1);
        List<Earning> rows = earningRepository.findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtAsc(partnerId, start, end);
        StringBuilder sb = new StringBuilder();
        sb.append("EarnedAt,OrderCode,Platform,Type,BaseAmount,IncentiveAmount,BonusAmount,TotalAmount,Description\n");
        for (Earning e : rows) {
            String orderCode = e.getOrder() != null ? e.getOrder().getOrderCode() : "";
            String platform = e.getOrder() != null ? e.getOrder().getPlatform().name() : "";
            sb.append(csvCell(e.getEarnedAt() != null ? e.getEarnedAt().toString() : ""))
                    .append(',').append(csvCell(orderCode))
                    .append(',').append(csvCell(platform))
                    .append(',').append(csvCell(e.getEarningType().name()))
                    .append(',').append(e.getBaseAmount())
                    .append(',').append(e.getIncentiveAmount())
                    .append(',').append(e.getBonusAmount())
                    .append(',').append(e.getTotalAmount())
                    .append(',').append(csvCell(e.getDescription() != null ? e.getDescription() : ""))
                    .append('\n');
        }
        return sb.toString();
    }

    private String csvCell(String raw) {
        String safe = raw == null ? "" : raw;
        if (!safe.isEmpty() && ("=+-@".indexOf(safe.charAt(0)) >= 0)) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private LocalDateTime resolveRangeStart(String range, LocalDate today) {
        if (range == null) {
            return today.minusDays(30).atStartOfDay();
        }
        return switch (range.trim().toUpperCase()) {
            case "TODAY" -> today.atStartOfDay();
            case "WEEK" -> today.minusDays(6).atStartOfDay();
            case "MONTH" -> today.withDayOfMonth(1).atStartOfDay();
            default -> today.minusYears(2).atStartOfDay();
        };
    }
}
