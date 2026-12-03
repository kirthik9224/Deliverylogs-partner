package com.deliverylog.controller;

import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.PlatformAccountService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class PlatformAccountController {

    private final PlatformAccountService accountService;
    private final PartnerLookupService lookupService;

    public PlatformAccountController(PlatformAccountService accountService, PartnerLookupService lookupService) {
        this.accountService = accountService;
        this.lookupService = lookupService;
    }

    @GetMapping
    public ResponseEntity<List<PartnerDtos.PlatformAccountResponse>> getAccounts(
            @AuthenticationPrincipal UserPrincipal principal) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(accountService.getAccounts(partner));
    }

    @PostMapping("/connect")
    public ResponseEntity<PartnerDtos.PlatformAccountResponse> connect(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PartnerDtos.ConnectAccountRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(accountService.connectAccount(partner, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<PartnerDtos.PlatformAccountResponse> disconnect(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(accountService.disconnectAccount(partner, id));
    }
}
