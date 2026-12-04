package com.deliverylog.controller;

import com.deliverylog.dto.AuthDtos;
import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.dto.SupportDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.AuthService;
import com.deliverylog.service.ComplaintService;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Staff-only administrative operations protected strictly with ROLE_ADMIN. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final ComplaintService complaintService;
    private final SupportService supportService;
    private final AuthService authService;
    private final DeliveryPartnerRepository partnerRepository;
    private final PartnerLookupService lookupService;
    private final DeliveryLogMapper mapper;

    public AdminController(
            ComplaintService complaintService,
            SupportService supportService,
            AuthService authService,
            DeliveryPartnerRepository partnerRepository,
            PartnerLookupService lookupService,
            DeliveryLogMapper mapper) {
        this.complaintService = complaintService;
        this.supportService = supportService;
        this.authService = authService;
        this.partnerRepository = partnerRepository;
        this.lookupService = lookupService;
        this.mapper = mapper;
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<ComplaintDtos.ComplaintResponse>> getAllComplaints(
            @RequestParam(defaultValue = "ALL") String stage,
            @RequestParam(defaultValue = "ALL") String category) {
        return ResponseEntity.ok(complaintService.getAllComplaints(stage, category));
    }

    @PostMapping("/complaints/{id}/analyze")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> analyzeComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.CompanyAnalyzeRequest request) {
        return ResponseEntity.ok(complaintService.analyzeByCompany(id, request));
    }

    @PostMapping("/complaints/{id}/escalate")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> escalateComplaint(
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.AuthorityEscalateRequest request) {
        return ResponseEntity.ok(complaintService.escalateToPartner(id, request));
    }

    @PostMapping("/complaints/{id}/resolve")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> resolveComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.ResolveComplaintRequest request) {
        DeliveryPartner adminPartner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.resolveComplaint(adminPartner, true, id, request));
    }

    @GetMapping("/support/tickets")
    public ResponseEntity<List<SupportDtos.SupportTicketResponse>> getAllSupportTickets() {
        return ResponseEntity.ok(supportService.getAllTickets());
    }

    @PatchMapping("/support/tickets/{id}")
    public ResponseEntity<SupportDtos.SupportTicketResponse> updateSupportTicket(
            @PathVariable Long id,
            @Valid @RequestBody SupportDtos.UpdateTicketStatusRequest request) {
        return ResponseEntity.ok(supportService.updateTicketStatus(id, request));
    }

    @GetMapping("/partners")
    public ResponseEntity<List<PartnerDtos.ProfileResponse>> listPartners() {
        return ResponseEntity.ok(partnerRepository.findAllByOrderByIdAsc().stream()
                .map(mapper::toProfileResponse)
                .toList());
    }

    @PostMapping("/users/{userId}/reset-token")
    public ResponseEntity<AuthDtos.AdminResetTokenResponse> issueResetToken(@PathVariable Long userId) {
        return ResponseEntity.ok(authService.adminIssuePasswordResetToken(userId));
    }
}
