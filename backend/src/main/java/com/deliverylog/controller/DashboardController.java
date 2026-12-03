package com.deliverylog.controller;

import com.deliverylog.dto.DashboardDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.DashboardService;
import com.deliverylog.service.PartnerLookupService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final PartnerLookupService lookupService;

    public DashboardController(DashboardService dashboardService, PartnerLookupService lookupService) {
        this.dashboardService = dashboardService;
        this.lookupService = lookupService;
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardDtos.DashboardSummaryResponse> getSummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(dashboardService.getSummary(partner));
    }
}
