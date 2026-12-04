package com.deliverylog.controller;

import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.AttendanceService;
import com.deliverylog.service.PartnerLookupService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final PartnerLookupService lookupService;

    public AttendanceController(AttendanceService attendanceService, PartnerLookupService lookupService) {
        this.attendanceService = attendanceService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<V2Dtos.PagedAttendanceResponse> getAttendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(attendanceService.getPartnerAttendance(partner.getId(), from, to, page, size));
    }

    @PostMapping("/check-in")
    public ResponseEntity<V2Dtos.AttendanceItemResponse> checkIn(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody(required = false) V2Dtos.CheckInRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(attendanceService.checkIn(partner, request));
    }

    @PostMapping("/check-out")
    public ResponseEntity<V2Dtos.AttendanceItemResponse> checkOut(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody(required = false) V2Dtos.CheckOutRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(attendanceService.checkOut(partner, request));
    }
}
