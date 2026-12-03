package com.deliverylog.controller;

import com.deliverylog.dto.WalletDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final PartnerLookupService lookupService;

    public WalletController(WalletService walletService, PartnerLookupService lookupService) {
        this.walletService = walletService;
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
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(walletService.getTransactions(partner.getId(), page, size));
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
            @RequestBody WalletDtos.SalaryCalcRequest request) {
        return ResponseEntity.ok(walletService.calculateSalary(request));
    }
}
