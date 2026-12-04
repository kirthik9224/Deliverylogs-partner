package com.deliverylog.controller;

import com.deliverylog.dto.SupportDtos;
import com.deliverylog.entity.User;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;
    private final PartnerLookupService lookupService;

    public SupportController(SupportService supportService, PartnerLookupService lookupService) {
        this.supportService = supportService;
        this.lookupService = lookupService;
    }

    @GetMapping("/tickets")
    public ResponseEntity<List<SupportDtos.SupportTicketResponse>> getTickets(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(supportService.getTickets(principal.getUserId(), page, size));
    }

    @PostMapping("/tickets")
    public ResponseEntity<SupportDtos.SupportTicketResponse> createTicket(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SupportDtos.CreateTicketRequest request) {
        User user = lookupService.getUser(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(supportService.createTicket(user, request));
    }

    @GetMapping("/faqs")
    public ResponseEntity<List<SupportDtos.FaqItem>> getFaqs() {
        return ResponseEntity.ok(supportService.getFaqs());
    }
}
