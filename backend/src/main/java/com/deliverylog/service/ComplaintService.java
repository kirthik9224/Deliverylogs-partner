package com.deliverylog.service;

import com.deliverylog.dto.ComplaintDtos;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.ComplaintStage;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.OrderStatus;
import com.deliverylog.entity.enums.SalaryImpactType;
import com.deliverylog.exception.ApiException;
import com.deliverylog.exception.ResourceNotFoundException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComplaintService {

    private final ProblemCatalogRepository problemCatalogRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintMessageRepository messageRepository;
    private final OrderRepository orderRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;
    private final DeliveryLogMapper mapper;

    public ComplaintService(
            ProblemCatalogRepository problemCatalogRepository,
            ComplaintRepository complaintRepository,
            ComplaintMessageRepository messageRepository,
            OrderRepository orderRepository,
            WalletService walletService,
            NotificationService notificationService,
            DeliveryLogMapper mapper) {
        this.problemCatalogRepository = problemCatalogRepository;
        this.complaintRepository = complaintRepository;
        this.messageRepository = messageRepository;
        this.orderRepository = orderRepository;
        this.walletService = walletService;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ComplaintDtos.ProblemCatalogResponse> getProblemCatalog() {
        return problemCatalogRepository.findByActiveTrueOrderByProblemNumberAsc().stream()
                .map(mapper::toProblemCatalogResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintDtos.ComplaintResponse> getComplaints(Long partnerId, String stageFilter, String categoryFilter) {
        return getComplaints(partnerId, stageFilter, categoryFilter, 0, 50);
    }

    @Transactional(readOnly = true)
    public List<ComplaintDtos.ComplaintResponse> getComplaints(
            Long partnerId, String stageFilter, String categoryFilter, int page, int size) {
        ComplaintStage stage = parseStage(stageFilter);
        String category = normalizeCategory(categoryFilter);
        Page<Complaint> result = complaintRepository.searchPartnerComplaints(
                partnerId, stage, category, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return result.getContent().stream().map(this::enrich).toList();
    }

    @Transactional(readOnly = true)
    public List<ComplaintDtos.ComplaintResponse> getAllComplaints(String stageFilter, String categoryFilter) {
        return getAllComplaints(stageFilter, categoryFilter, 0, 50);
    }

    @Transactional(readOnly = true)
    public List<ComplaintDtos.ComplaintResponse> getAllComplaints(
            String stageFilter, String categoryFilter, int page, int size) {
        ComplaintStage stage = parseStage(stageFilter);
        String category = normalizeCategory(categoryFilter);
        Page<Complaint> result = complaintRepository.searchAdminComplaints(
                stage, category, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return result.getContent().stream().map(this::enrich).toList();
    }

    private ComplaintStage parseStage(String stageFilter) {
        if (stageFilter == null || stageFilter.isBlank() || "ALL".equalsIgnoreCase(stageFilter)) {
            return null;
        }
        try {
            return ComplaintStage.valueOf(stageFilter.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported complaint stage filter: " + stageFilter);
        }
    }

    private String normalizeCategory(String categoryFilter) {
        if (categoryFilter == null || categoryFilter.isBlank() || "ALL".equalsIgnoreCase(categoryFilter)) {
            return null;
        }
        return categoryFilter.trim().toLowerCase();
    }

    /**
     * Stage 1: Customer raises ticket only based on the received/experienced order condition.
     */
    @Transactional
    public ComplaintDtos.ComplaintResponse raiseCustomerComplaint(
            DeliveryPartner partner, ComplaintDtos.RaiseCustomerComplaintRequest request) {
        ProblemCatalog problem = problemCatalogRepository.findById(request.problemId())
                .orElseThrow(() -> new ResourceNotFoundException("Problem type not found"));

        Order order = null;
        if (request.orderId() != null) {
            order = orderRepository.findById(request.orderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
            if (order.getAssignedPartner() == null || !order.getAssignedPartner().getId().equals(partner.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Order does not belong to this partner");
            }
            if (order.getStatus() == OrderStatus.ASSIGNED) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Customer complaint can only be raised after the order has been handled/received");
            }
        }

        Complaint c = new Complaint();
        c.setComplaintNumber("CMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        c.setOrder(order);
        c.setPartner(partner);
        c.setProblem(problem);
        c.setCategory(problem.getCategory());
        c.setRaisedByRole("CUSTOMER");
        c.setCustomerName(request.customerName() != null && !request.customerName().isBlank()
                ? request.customerName().trim()
                : (order != null ? order.getCustomerName() : "Customer"));
        c.setOrderCondition(request.orderCondition() != null && !request.orderCondition().isBlank()
                ? request.orderCondition().trim()
                : (order != null ? order.getStatus().name() : "REPORTED"));
        c.setDescription(request.description().trim());
        c.setWorkflowStage(ComplaintStage.CUSTOMER_RAISED);
        c.setSalaryImpactType(problem.getSalaryImpactType());
        c.setSalaryImpactAmount(problem.getDefaultImpactAmount());
        c = complaintRepository.save(c);

        addSystemMessage(c, "CUSTOMER", c.getCustomerName(), "CHAT",
                "Customer raised complaint for \"" + problem.getName() + "\": " + c.getDescription(), null);

        return enrich(c);
    }

    /**
     * Stage 2: Company operations team (ADMIN) analyzes the customer complaint before escalating.
     */
    @Transactional
    public ComplaintDtos.ComplaintResponse analyzeByCompany(
            Long complaintId, ComplaintDtos.CompanyAnalyzeRequest request) {
        Complaint c = getComplaintForAdmin(complaintId);
        if (c.getWorkflowStage() != ComplaintStage.CUSTOMER_RAISED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only CUSTOMER_RAISED complaints can enter company analysis");
        }
        c.setWorkflowStage(ComplaintStage.COMPANY_ANALYZING);
        c.setCompanyAnalysisNotes(request.analysisNotes().trim());
        c = complaintRepository.save(c);

        addSystemMessage(c, "COMPANY_OPS", "DeliveryLog Quality Analyst", "CHAT",
                "Company Analysis Started: " + c.getCompanyAnalysisNotes(), null);

        return enrich(c);
    }

    /**
     * Stage 3: Company authorities (ADMIN) escalate the analyzed problem onto the Delivery Partner.
     */
    @Transactional
    public ComplaintDtos.ComplaintResponse escalateToPartner(
            Long complaintId, ComplaintDtos.AuthorityEscalateRequest request) {
        Complaint c = getComplaintForAdmin(complaintId);
        if (c.getWorkflowStage() != ComplaintStage.COMPANY_ANALYZING
                && c.getWorkflowStage() != ComplaintStage.CUSTOMER_RAISED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Complaint must be raised/analyzed before escalation to partner");
        }
        DeliveryPartner targetPartner = c.getPartner();
        String authority = request.authorityName() != null && !request.authorityName().isBlank()
                ? request.authorityName().trim() : "Operations Authority";
        c.setWorkflowStage(ComplaintStage.ESCALATED_TO_PARTNER);
        c.setAuthorityEscalatedBy(authority);
        c.setAuthorityNotes(request.authorityNotes().trim());
        if (request.salaryImpactType() != null) {
            c.setSalaryImpactType(request.salaryImpactType());
        }
        if (request.salaryImpactAmount() != null) {
            c.setSalaryImpactAmount(request.salaryImpactAmount());
        }
        c.setEscalatedAt(LocalDateTime.now());
        c = complaintRepository.save(c);

        addSystemMessage(c, "AUTHORITY", authority, "CHAT",
                "Ticket escalated to Delivery Partner: " + c.getAuthorityNotes(), null);

        notificationService.createNotification(
                targetPartner.getUser(),
                c.getOrder(),
                NotificationCategory.DELIVERY_UPDATE,
                "Authority Ticket Escalated: " + c.getComplaintNumber(),
                c.getProblem().getName() + " (" + c.getCategory() + ") requires your resolution via Chat or Call.");

        return enrich(c);
    }

    /**
     * Stage 4a: Authenticated partner or admin communicates via Chat or Call ONLY after authority escalation.
     */
    @Transactional
    public ComplaintDtos.ComplaintResponse addMessageOrCall(
            DeliveryPartner actorPartner, boolean isAdmin, Long complaintId, ComplaintDtos.AddComplaintMessageRequest request) {
        Complaint c = isAdmin
                ? getComplaintForAdmin(complaintId)
                : getOwnedComplaint(actorPartner.getId(), complaintId);
        if (c.getWorkflowStage() != ComplaintStage.ESCALATED_TO_PARTNER
                && c.getWorkflowStage() != ComplaintStage.PARTNER_IN_PROGRESS) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Delivery partner can only chat or call once company authorities escalate this ticket");
        }
        if (!isAdmin && c.getWorkflowStage() == ComplaintStage.ESCALATED_TO_PARTNER) {
            c.setWorkflowStage(ComplaintStage.PARTNER_IN_PROGRESS);
            c = complaintRepository.save(c);
        }

        String channel = "CALL".equalsIgnoreCase(request.channelType()) ? "CALL" : "CHAT";
        String senderRole = isAdmin ? "AUTHORITY" : "PARTNER";
        String senderName = actorPartner.getUser().getFullName();

        addSystemMessage(c, senderRole, senderName, channel, request.messageText().trim(), request.callDurationSec());
        return enrich(c);
    }

    /**
     * Stage 4b: Resolve escalated ticket and settle salary/wallet impact. Only ADMIN can waive penalties.
     */
    @Transactional
    public ComplaintDtos.ComplaintResponse resolveComplaint(
            DeliveryPartner actorPartner, boolean isAdmin, Long complaintId, ComplaintDtos.ResolveComplaintRequest request) {
        Complaint c = isAdmin
                ? getComplaintForAdmin(complaintId)
                : getOwnedComplaint(actorPartner.getId(), complaintId);
        if (c.getWorkflowStage() != ComplaintStage.ESCALATED_TO_PARTNER
                && c.getWorkflowStage() != ComplaintStage.PARTNER_IN_PROGRESS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only escalated partner tickets can be resolved");
        }

        if (Boolean.TRUE.equals(request.waivePenalty()) && !isAdmin) {
            throw new AccessDeniedException("Only operations administrators can waive complaint penalties");
        }

        c.setWorkflowStage(ComplaintStage.RESOLVED);
        c.setResolutionNotes(request.resolutionNotes().trim());
        c.setResolvedAt(LocalDateTime.now());
        if (Boolean.TRUE.equals(request.waivePenalty()) && c.getSalaryImpactType() == SalaryImpactType.PENALTY) {
            c.setSalaryImpactType(SalaryImpactType.NONE);
            c.setSalaryImpactAmount(BigDecimal.ZERO);
        }
        c = complaintRepository.save(c);

        DeliveryPartner targetPartner = c.getPartner();
        walletService.applyComplaintSalaryAdjustment(targetPartner, c, c.getSalaryImpactType(), c.getSalaryImpactAmount());

        addSystemMessage(c, isAdmin ? "AUTHORITY" : "PARTNER", actorPartner.getUser().getFullName(), "CHAT",
                "Ticket Resolved: " + c.getResolutionNotes(), null);

        notificationService.createNotification(
                targetPartner.getUser(),
                c.getOrder(),
                NotificationCategory.PAYMENT,
                "Complaint Resolved: " + c.getComplaintNumber(),
                "Resolution recorded. Salary impact: " + c.getSalaryImpactType() + " ₹" + c.getSalaryImpactAmount());

        return enrich(c);
    }

    private Complaint getComplaintForAdmin(Long complaintId) {
        return complaintRepository.findWithDetailsById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint ticket not found"));
    }

    private Complaint getOwnedComplaint(Long partnerId, Long complaintId) {
        return complaintRepository.findByIdAndPartnerId(complaintId, partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint ticket not found"));
    }

    private void addSystemMessage(
            Complaint c, String role, String name, String channel, String text, Integer callDurationSec) {
        ComplaintMessage msg = new ComplaintMessage();
        msg.setComplaint(c);
        msg.setSenderRole(role);
        msg.setSenderName(name);
        msg.setChannelType(channel);
        msg.setMessageText(text);
        msg.setCallDurationSec(callDurationSec);
        msg.setSentAt(LocalDateTime.now());
        messageRepository.save(msg);
    }

    private ComplaintDtos.ComplaintResponse enrich(Complaint c) {
        List<ComplaintMessage> msgs = messageRepository.findByComplaintIdOrderBySentAtAsc(c.getId());
        return mapper.toComplaintResponse(c, msgs);
    }
}
