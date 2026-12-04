package com.deliverylog.controller;

import com.deliverylog.dto.AuthDtos;
import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.dto.PartnerDtos;
import com.deliverylog.dto.SupportDtos;
import com.deliverylog.dto.V2Dtos;
import com.deliverylog.entity.DeliveryPartner;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.DeliveryPartnerRepository;
import com.deliverylog.security.UserPrincipal;
import com.deliverylog.service.ActivityLogService;
import com.deliverylog.service.AdminOperationsService;
import com.deliverylog.service.AnalyticsService;
import com.deliverylog.service.AuthService;
import com.deliverylog.service.ComplaintService;
import com.deliverylog.service.PartnerLookupService;
import com.deliverylog.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
    private final AdminOperationsService adminOperationsService;
    private final AnalyticsService analyticsService;
    private final ActivityLogService activityLogService;
    private final DeliveryPartnerRepository partnerRepository;
    private final PartnerLookupService lookupService;
    private final DeliveryLogMapper mapper;

    public AdminController(
            ComplaintService complaintService,
            SupportService supportService,
            AuthService authService,
            AdminOperationsService adminOperationsService,
            AnalyticsService analyticsService,
            ActivityLogService activityLogService,
            DeliveryPartnerRepository partnerRepository,
            PartnerLookupService lookupService,
            DeliveryLogMapper mapper) {
        this.complaintService = complaintService;
        this.supportService = supportService;
        this.authService = authService;
        this.adminOperationsService = adminOperationsService;
        this.analyticsService = analyticsService;
        this.activityLogService = activityLogService;
        this.partnerRepository = partnerRepository;
        this.lookupService = lookupService;
        this.mapper = mapper;
    }

    @GetMapping("/overview")
    public ResponseEntity<V2Dtos.AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(adminOperationsService.getOverview());
    }

    @GetMapping("/orders")
    public ResponseEntity<V2Dtos.PagedAdminOrdersResponse> getOrders(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminOperationsService.getOrders(status, q, page, size));
    }

    @PostMapping("/orders")
    public ResponseEntity<V2Dtos.AdminOrderSummary> createOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody V2Dtos.AdminCreateOrderRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminOperationsService.createOrder(actor.getUser(), request));
    }

    @PostMapping("/orders/{id}/assign")
    public ResponseEntity<V2Dtos.AdminOrderSummary> assignOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody V2Dtos.AssignOrderRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.ok(adminOperationsService.assignOrder(actor.getUser(), id, request));
    }

    @GetMapping("/complaints")
    public ResponseEntity<List<ComplaintDtos.ComplaintResponse>> getAllComplaints(
            @RequestParam(defaultValue = "ALL") String stage,
            @RequestParam(defaultValue = "ALL") String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(complaintService.getAllComplaints(stage, category, page, size));
    }

    @PostMapping("/complaints/{id}/analyze")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> analyzeComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.CompanyAnalyzeRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        ComplaintDtos.ComplaintResponse res = complaintService.analyzeByCompany(id, request);
        activityLogService.recordAdminAudit(
                actor.getUser(), "ANALYZE_COMPLAINT", "Complaint", id,
                "Moved complaint " + res.complaintNumber() + " to COMPANY_ANALYZING.");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/complaints/{id}/escalate")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> escalateComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.AuthorityEscalateRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        ComplaintDtos.ComplaintResponse res = complaintService.escalateToPartner(id, request);
        activityLogService.recordAdminAudit(
                actor.getUser(), "ESCALATE_COMPLAINT", "Complaint", id,
                "Escalated complaint " + res.complaintNumber() + " to partner.");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/complaints/{id}/resolve")
    public ResponseEntity<ComplaintDtos.ComplaintResponse> resolveComplaint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ComplaintDtos.ResolveComplaintRequest request) {
        DeliveryPartner adminPartner = lookupService.getPartner(principal);
        ComplaintDtos.ComplaintResponse res = complaintService.resolveComplaint(adminPartner, true, id, request);
        activityLogService.recordAdminAudit(
                adminPartner.getUser(), "RESOLVE_COMPLAINT", "Complaint", id,
                "Resolved complaint " + res.complaintNumber() + " (waivePenalty=" + Boolean.TRUE.equals(request.waivePenalty()) + ").");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/support/tickets")
    public ResponseEntity<List<SupportDtos.SupportTicketResponse>> getAllSupportTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(supportService.getAllTickets(page, size));
    }

    @PatchMapping("/support/tickets/{id}")
    public ResponseEntity<SupportDtos.SupportTicketResponse> updateSupportTicket(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SupportDtos.UpdateTicketStatusRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        SupportDtos.SupportTicketResponse res = supportService.updateTicketStatus(id, request);
        activityLogService.recordAdminAudit(
                actor.getUser(), "UPDATE_TICKET", "SupportTicket", id,
                "Updated ticket " + res.ticketNumber() + " to " + res.status() + ".");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/partners")
    public ResponseEntity<List<PartnerDtos.ProfileResponse>> listPartners(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(partnerRepository.findAllByOrderByIdAsc(
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
                .getContent().stream()
                .map(mapper::toProfileResponse)
                .toList());
    }

    @GetMapping("/partners/search")
    public ResponseEntity<V2Dtos.PagedAdminPartnersResponse> searchPartners(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminOperationsService.getPartners(q, page, size));
    }

    @PatchMapping("/partners/{partnerId}/status")
    public ResponseEntity<V2Dtos.AdminPartnerSummary> updatePartnerStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long partnerId,
            @Valid @RequestBody V2Dtos.PartnerStatusRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.ok(adminOperationsService.updatePartnerStatus(actor.getUser(), partnerId, request));
    }

    @PostMapping("/users/{userId}/reset-token")
    public ResponseEntity<AuthDtos.AdminResetTokenResponse> issueResetToken(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        AuthDtos.AdminResetTokenResponse res = authService.adminIssuePasswordResetToken(userId);
        activityLogService.recordAdminAudit(
                actor.getUser(), "ISSUE_RESET_TOKEN", "User", userId,
                "Issued single-use password reset token for user ID " + userId + ".");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/shifts")
    public ResponseEntity<V2Dtos.PagedAdminShiftsResponse> getShifts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminOperationsService.getShifts(page, size));
    }

    @PostMapping("/shifts")
    public ResponseEntity<PartnerDtos.ShiftResponse> createShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody V2Dtos.AdminCreateShiftRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminOperationsService.createShift(actor.getUser(), request));
    }

    @PatchMapping("/shifts/{id}/cancel")
    public ResponseEntity<PartnerDtos.ShiftResponse> cancelShift(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.ok(adminOperationsService.cancelShift(actor.getUser(), id));
    }

    @GetMapping("/analytics")
    public ResponseEntity<V2Dtos.PeriodAnalyticsResponse> getFleetAnalytics(
            @RequestParam(defaultValue = "WEEKLY") String period) {
        return ResponseEntity.ok(analyticsService.getFleetAnalytics(period));
    }

    @GetMapping(value = "/reports/operations.csv", produces = "text/csv")
    public ResponseEntity<String> exportOperationsCsv(
            @RequestParam(defaultValue = "WEEKLY") String period) {
        String csv = analyticsService.exportFleetOperationsCsv(period);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=deliverylog-operations-" + period.toLowerCase() + ".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<V2Dtos.PagedAuditLogsResponse> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(activityLogService.getAdminAuditLogs(page, size));
    }

    @GetMapping("/attendance")
    public ResponseEntity<V2Dtos.PagedAdminAttendanceResponse> getAttendance(
            @RequestParam(defaultValue = "ALL") String adherence,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminOperationsService.getAttendance(adherence, q, page, size));
    }

    @GetMapping("/payouts")
    public ResponseEntity<V2Dtos.PagedAdminPayoutsResponse> getPayouts(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminOperationsService.getPayouts(status, page, size));
    }

    @PostMapping("/payouts")
    public ResponseEntity<V2Dtos.AdminPayoutSummary> createPayout(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody V2Dtos.AdminCreatePayoutRequest request) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminOperationsService.createPayout(actor.getUser(), request));
    }

    @PostMapping("/payouts/{id}/settle")
    public ResponseEntity<V2Dtos.AdminPayoutSummary> settlePayout(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        DeliveryPartner actor = lookupService.getPartner(principal);
        return ResponseEntity.ok(adminOperationsService.settlePayout(actor.getUser(), id));
    }
}
