package com.deliverylog.controller;

import com.deliverylog.dto.EarningsDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.EarningsService;
import com.deliverylog.service.PartnerLookupService;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class EarningsController {

    private final EarningsService earningsService;
    private final PartnerLookupService lookupService;

    public EarningsController(EarningsService earningsService, PartnerLookupService lookupService) {
        this.earningsService = earningsService;
        this.lookupService = lookupService;
    }

    @GetMapping("/earnings/summary")
    public ResponseEntity<EarningsDtos.EarningsSummaryResponse> getSummary(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "WEEK") String range) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(earningsService.getSummary(partner, range));
    }

    @GetMapping("/earnings/history")
    public ResponseEntity<EarningsDtos.PagedEarningsResponse> getHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "MONTH") String range,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(earningsService.getHistory(partner.getId(), range, page, size));
    }

    @GetMapping("/payouts")
    public ResponseEntity<List<EarningsDtos.PayoutResponse>> getPayouts(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(earningsService.getPayouts(partner.getId()));
    }

    @GetMapping(value = "/earnings/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "MONTH") String range) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        String csv = earningsService.exportStatementCsv(partner.getId(), range);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"deliverylog-earnings.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
