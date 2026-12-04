package com.deliverylog.dto;

import com.deliverylog.entity.enums.ComplaintStage;
import com.deliverylog.entity.enums.PlatformName;
import com.deliverylog.entity.enums.SalaryImpactType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ComplaintDtos {

    private ComplaintDtos() {}

    public record ProblemCatalogResponse(
        Long id,
        Integer problemNumber,
        String code,
        String name,
        String category,
        String sourceGroup,
        SalaryImpactType salaryImpactType,
        BigDecimal defaultImpactAmount
    ) {}

    public record ComplaintMessageResponse(
        Long id,
        String senderRole,
        String senderName,
        String channelType,
        String messageText,
        Integer callDurationSec,
        LocalDateTime sentAt
    ) {}

    public record ComplaintResponse(
        Long id,
        String complaintNumber,
        Long orderId,
        String orderCode,
        PlatformName orderPlatform,
        Long problemId,
        Integer problemNumber,
        String problemName,
        String category,
        String raisedByRole,
        String customerName,
        String orderCondition,
        String description,
        ComplaintStage workflowStage,
        String companyAnalysisNotes,
        String authorityEscalatedBy,
        String authorityNotes,
        SalaryImpactType salaryImpactType,
        BigDecimal salaryImpactAmount,
        String resolutionNotes,
        LocalDateTime escalatedAt,
        LocalDateTime resolvedAt,
        LocalDateTime createdAt,
        List<ComplaintMessageResponse> messages
    ) {}

    public record RaiseCustomerComplaintRequest(
        Long orderId,
        @NotNull(message = "Problem type is required") Long problemId,
        String customerName,
        String orderCondition,
        @NotBlank(message = "Complaint description is required") String description
    ) {}

    public record CompanyAnalyzeRequest(
        @NotBlank(message = "Company analysis notes are required") String analysisNotes
    ) {}

    public record AuthorityEscalateRequest(
        String authorityName,
        @NotBlank(message = "Authority escalation notes are required") String authorityNotes,
        SalaryImpactType salaryImpactType,
        @DecimalMin(value = "0.00", message = "Salary impact amount cannot be negative")
        BigDecimal salaryImpactAmount
    ) {}

    public record AddComplaintMessageRequest(
        @NotBlank(message = "Channel type is required (CHAT or CALL)") String channelType,
        @NotBlank(message = "Message or call summary is required") String messageText,
        String senderRole,
        Integer callDurationSec
    ) {}

    public record ResolveComplaintRequest(
        @NotBlank(message = "Resolution notes are required") String resolutionNotes,
        Boolean waivePenalty
    ) {}

    public record OrderReviewResponse(
        Long id,
        Long orderId,
        String orderCode,
        String customerName,
        PlatformName platform,
        Integer rating,
        String comment,
        LocalDateTime reviewedAt
    ) {}

    public record ReviewsSummaryResponse(
        Double averageRating,
        long totalReviews,
        List<OrderReviewResponse> reviews
    ) {}

    public record CreateReviewRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotBlank(message = "Review comment is required") String comment,
        String customerName
    ) {}
}
