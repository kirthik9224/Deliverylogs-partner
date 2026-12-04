package com.deliverylog.controller;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.ActivityLogService;
import com.deliverylog.service.AnalyticsService;
import com.deliverylog.service.PartnerLookupService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final ActivityLogService activityLogService;
    private final PartnerLookupService lookupService;

    public AnalyticsController(
            AnalyticsService analyticsService,
            ActivityLogService activityLogService,
            PartnerLookupService lookupService) {
        this.analyticsService = analyticsService;
        this.activityLogService = activityLogService;
        this.lookupService = lookupService;
    }

    @GetMapping("/analytics/performance")
    public ResponseEntity<V2Dtos.PeriodAnalyticsResponse> getPerformance(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "WEEKLY") String period) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(analyticsService.getPartnerAnalytics(partner.getId(), period));
    }

    @GetMapping("/activity")
    public ResponseEntity<V2Dtos.PagedActivityResponse> getActivityFeed(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(activityLogService.getPartnerActivity(partner.getId(), page, size));
    }
}
