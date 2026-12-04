package com.deliverylog.controller;

import com.deliverylog.dto.WalletDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.AnalyticsService;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.WalletService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final AnalyticsService analyticsService;
    private final PartnerLookupService lookupService;

    public WalletController(
            WalletService walletService,
            AnalyticsService analyticsService,
            PartnerLookupService lookupService) {
        this.walletService = walletService;
        this.analyticsService = analyticsService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<WalletDtos.WalletSummaryResponse> getSummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(walletService.getSummary(partner));
    }

    @GetMapping("/transactions")
    public ResponseEntity<WalletDtos.PagedWalletTransactionsResponse> getTransactions(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(walletService.getTransactions(partner.getId(), q, from, to, page, size));
    }

    @GetMapping(value = "/transactions/export", produces = "text/csv")
    public ResponseEntity<String> exportTransactionsCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        String csv = analyticsService.exportWalletTransactionsCsv(partner.getId(), from, to, q);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=deliverylog-wallet-ledger.csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<WalletDtos.WalletTransactionResponse> withdraw(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody WalletDtos.WithdrawRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(walletService.withdraw(partner, request));
    }

    @PostMapping("/calculate-salary")
    public ResponseEntity<WalletDtos.SalaryCalcResponse> calculateSalary(
            @Valid @RequestBody WalletDtos.SalaryCalcRequest request) {
        return ResponseEntity.ok(walletService.calculateSalary(request));
    }
}
