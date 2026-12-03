package com.deliverylog.controller;

import com.deliverylog.dto.TrackingDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {

    private final TrackingService trackingService;
    private final PartnerLookupService lookupService;

    public TrackingController(TrackingService trackingService, PartnerLookupService lookupService) {
        this.trackingService = trackingService;
        this.lookupService = lookupService;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<TrackingDtos.TrackingResponse> getTracking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long orderId) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(trackingService.getTracking(partner, orderId));
    }

    @PostMapping("/{orderId}/location")
    public ResponseEntity<TrackingDtos.TrackingResponse> updateLocation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long orderId,
            @Valid @RequestBody TrackingDtos.UpdateLocationRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(trackingService.recordLocation(partner, orderId, request));
    }
}
