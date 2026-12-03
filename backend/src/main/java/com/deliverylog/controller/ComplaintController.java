package com.deliverylog.controller;

import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.ComplaintService;
import com.deliverylog.service.PartnerLookupService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final PartnerLookupService lookupService;

    public ComplaintController(ComplaintService complaintService, PartnerLookupService lookupService) {
        this.complaintService = complaintService;
        this.lookupService = lookupService;
    }

    @GetMapping("/problems")
    public ResponseEntity<List<ComplaintDtos.ProblemCatalogResponse>> getProblems() {
        return ResponseEntity.ok(complaintService.getProblemCatalog());
    }

    @GetMapping
    public ResponseEntity<List<ComplaintDtos.ComplaintResponse>> getComplaints(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "ALL") String stage,
            @RequestParam(defaultValue = "ALL") String category) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.getComplaints(partner.getId(), stage, category));
    }

    @PostMapping("/customer-raise")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> raiseCustomerComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ComplaintDtos.RaiseCustomerComplaintRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(complaintService.raiseCustomerComplaint(partner, request));
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> analyzeByCompany(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.CompanyAnalyzeRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.analyzeByCompany(partner, id, request));
    }

    @PostMapping("/{id}/escalate")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> escalateToPartner(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.AuthorityEscalateRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.escalateToPartner(partner, id, request));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> addMessageOrCall(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.AddComplaintMessageRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.addMessageOrCall(partner, id, request));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> resolveComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.ResolveComplaintRequest request) {
        DeliveryPartner partner = lookupService.getPartner(principal);
        return ResponseEntity.ok(complaintService.resolveComplaint(partner, id, request));
    }
}
