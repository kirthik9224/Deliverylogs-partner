package com.deliverylog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.deliverylog.dto.EarningsDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.entity.Earning;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.EarningRepository;
import com.deliverylog.repository.OrderRepository;
import com.deliverylog.repository.PayoutRepository;
import com.deliverylog.service.EarningsService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EarningsServiceTest {

    @Mock
    private EarningRepository earningRepository;
    @Mock
    private PayoutRepository payoutRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private DeliveryLogMapper mapper;

    @InjectMocks
    private EarningsService earningsService;

    @Test
    void summaryAggregatesEarningsAndBuildsSevenDayChart() {
        DeliveryPartner partner = new DeliveryPartner();
        partner.setId(1L);

        Earning todayEarning = new Earning();
        todayEarning.setTotalAmount(new BigDecimal("125.00"));
        todayEarning.setEarnedAt(LocalDateTime.now());

        when(earningRepository.sumTotalSince(eq(1L), any())).thenReturn(new BigDecimal("325.00"));
        when(earningRepository.sumIncentivesSince(eq(1L), any())).thenReturn(new BigDecimal("45.00"));
        when(earningRepository.sumBonusesSince(eq(1L), any())).thenReturn(new BigDecimal("20.00"));
        when(orderRepository.countByAssignedPartnerIdAndStatus(1L, OrderStatus.DELIVERED)).thenReturn(3L);
        when(earningRepository.findByPartnerIdAndEarnedAtBetweenOrderByEarnedAtAsc(eq(1L), any(), any()))
                .thenReturn(List.of(todayEarning));

        EarningsDtos.EarningsSummaryResponse summary = earningsService.getSummary(partner, "WEEK");

        assertEquals(new BigDecimal("325.00"), summary.todaysEarnings());
        assertEquals(new BigDecimal("45.00"), summary.totalIncentives());
        assertEquals(3L, summary.totalCompletedDeliveries());
        assertEquals(7, summary.dailyChart().size());
    }
}
