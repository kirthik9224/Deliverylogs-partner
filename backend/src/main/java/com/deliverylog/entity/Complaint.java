package com.deliverylog.entity;

import com.deliverylog.entity.enums.ComplaintStage;
import com.deliverylog.entity.enums.SalaryImpactType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
public class Complaint extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "complaint_number", nullable = false, unique = true, length = 40)
    private String complaintNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private DeliveryPartner partner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private ProblemCatalog problem;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "raised_by_role", nullable = false, length = 30)
    private String raisedByRole = "CUSTOMER";

    @Column(name = "customer_name", length = 120)
    private String customerName;

    @Column(name = "order_condition", length = 60)
    private String orderCondition;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "workflow_stage", nullable = false, length = 35)
    private ComplaintStage workflowStage = ComplaintStage.CUSTOMER_RAISED;

    @Column(name = "company_analysis_notes", columnDefinition = "TEXT")
    private String companyAnalysisNotes;

    @Column(name = "authority_escalated_by", length = 120)
    private String authorityEscalatedBy;

    @Column(name = "authority_notes", columnDefinition = "TEXT")
    private String authorityNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "salary_impact_type", nullable = false, length = 30)
    private SalaryImpactType salaryImpactType = SalaryImpactType.NONE;

    @Column(name = "salary_impact_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal salaryImpactAmount = BigDecimal.ZERO;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "escalated_at")
    private LocalDateTime escalatedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getComplaintNumber() { return complaintNumber; }
    public void setComplaintNumber(String complaintNumber) { this.complaintNumber = complaintNumber; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public DeliveryPartner getPartner() { return partner; }
    public void setPartner(DeliveryPartner partner) { this.partner = partner; }

    public ProblemCatalog getProblem() { return problem; }
    public void setProblem(ProblemCatalog problem) { this.problem = problem; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getRaisedByRole() { return raisedByRole; }
    public void setRaisedByRole(String raisedByRole) { this.raisedByRole = raisedByRole; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getOrderCondition() { return orderCondition; }
    public void setOrderCondition(String orderCondition) { this.orderCondition = orderCondition; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ComplaintStage getWorkflowStage() { return workflowStage; }
    public void setWorkflowStage(ComplaintStage workflowStage) { this.workflowStage = workflowStage; }

    public String getCompanyAnalysisNotes() { return companyAnalysisNotes; }
    public void setCompanyAnalysisNotes(String companyAnalysisNotes) { this.companyAnalysisNotes = companyAnalysisNotes; }

    public String getAuthorityEscalatedBy() { return authorityEscalatedBy; }
    public void setAuthorityEscalatedBy(String authorityEscalatedBy) { this.authorityEscalatedBy = authorityEscalatedBy; }

    public String getAuthorityNotes() { return authorityNotes; }
    public void setAuthorityNotes(String authorityNotes) { this.authorityNotes = authorityNotes; }

    public SalaryImpactType getSalaryImpactType() { return salaryImpactType; }
    public void setSalaryImpactType(SalaryImpactType salaryImpactType) { this.salaryImpactType = salaryImpactType; }

    public BigDecimal getSalaryImpactAmount() { return salaryImpactAmount; }
    public void setSalaryImpactAmount(BigDecimal salaryImpactAmount) { this.salaryImpactAmount = salaryImpactAmount; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    public LocalDateTime getEscalatedAt() { return escalatedAt; }
    public void setEscalatedAt(LocalDateTime escalatedAt) { this.escalatedAt = escalatedAt; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
