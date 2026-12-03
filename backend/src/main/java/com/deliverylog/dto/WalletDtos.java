package com.deliverylog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class WalletDtos {

    private WalletDtos() {}

    public record SalaryBreakdownResponse(
        BigDecimal basePay,
        BigDecimal incentives,
        BigDecimal timingBonuses,
        BigDecimal tips,
        BigDecimal issueCredits,
        BigDecimal issuePenalties,
        BigDecimal netCalculatedSalary,
        long beforeTimeOrders,
        long onTimeOrders,
        long afterTimeOrders
    ) {}

    public record WalletSummaryResponse(
        BigDecimal availableBalance,
        BigDecimal pendingBalance,
        BigDecimal totalEarned,
        BigDecimal totalDeductions,
        BigDecimal totalWithdrawn,
        String payoutAccountLabel,
        SalaryBreakdownResponse salaryBreakdown
    ) {}

    public record WalletTransactionResponse(
        Long id,
        String txReference,
        Long orderId,
        Long complaintId,
        String txType,
        String direction,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String status,
        String destination,
        String description,
        LocalDateTime occurredAt
    ) {}

    public record PagedWalletTransactionsResponse(
        List<WalletTransactionResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
    ) {}

    public record WithdrawRequest(
        @NotNull(message = "Withdrawal amount is required")
        @DecimalMin(value = "1.00", message = "Minimum withdrawal is ₹1.00")
        BigDecimal amount,
        @NotBlank(message = "Destination account is required")
        String destination
    ) {}

    public record SalaryCalcRequest(
        BigDecimal baseOrderEarnings,
        Integer beforeTimeCount,
        Integer onTimeCount,
        Integer afterTimeCount,
        BigDecimal tipsAmount,
        List<Long> selectedProblemIds
    ) {}

    public record SalaryCalcItem(
        Long problemId,
        String problemName,
        String category,
        String impactType,
        BigDecimal amount
    ) {}

    public record SalaryCalcResponse(
        BigDecimal baseOrderEarnings,
        BigDecimal timingAdjustment,
        BigDecimal tipsAmount,
        BigDecimal issueCredits,
        BigDecimal issuePenalties,
        BigDecimal netSalary,
        List<SalaryCalcItem> appliedIssues
    ) {}
}
