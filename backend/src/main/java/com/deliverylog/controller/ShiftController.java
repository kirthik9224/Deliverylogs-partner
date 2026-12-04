package com.deliverylog.controller;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.ShiftService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shifts")
public class ShiftController {

    private final ShiftService shiftService;
    private final PartnerLookupService lookupService;

    public ShiftController(ShiftService shiftService, PartnerLookupService lookupService) {
        this.shiftService = shiftService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<List<PartnerDtos.ShiftResponse>> getShifts(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(shiftService.getShifts(partner.getId(), page, size));
    }

    @PostMapping("/start")
    public ResponseEntity<PartnerDtos.ShiftResponse> startShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) PartnerDtos.StartShiftRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(shiftService.startShift(partner, request));
    }

    @PostMapping("/end")
    public ResponseEntity<PartnerDtos.ShiftResponse> endShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) PartnerDtos.EndShiftRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(shiftService.endShift(partner, request));
    }

    @PostMapping("/schedule")
    public ResponseEntity<PartnerDtos.ShiftResponse> scheduleShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PartnerDtos.ScheduleShiftRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.scheduleShift(partner, request));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<PartnerDtos.ShiftResponse> cancelShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(shiftService.cancelShift(partner, id));
    }
}
