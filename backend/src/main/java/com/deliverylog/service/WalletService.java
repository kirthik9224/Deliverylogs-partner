package com.deliverylog.service;

import com.deliverylog.dto.WalletDtos;
import com.deliverylog.entity.*;
import com.deliverylog.entity.enums.NotificationCategory;
import com.deliverylog.entity.enums.SalaryImpactType;
import com.deliverylog.entity.enums.TimingStatus;
import com.deliverylog.exception.ApiException;
import com.deliverylog.mapper.DeliveryLogMapper;
import com.deliverylog.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final WalletAccountRepository walletRepository;
    private final WalletTransactionRepository txRepository;
    private final EarningRepository earningRepository;
    private final OrderRepository orderRepository;
    private final ProblemCatalogRepository problemCatalogRepository;
    private final NotificationService notificationService;
    private final DeliveryLogMapper mapper;

    public WalletService(
            WalletAccountRepository walletRepository,
            WalletTransactionRepository txRepository,
            EarningRepository earningRepository,
            OrderRepository orderRepository,
            ProblemCatalogRepository problemCatalogRepository,
            NotificationService notificationService,
            DeliveryLogMapper mapper) {
        this.walletRepository = walletRepository;
        this.txRepository = txRepository;
        this.earningRepository = earningRepository;
        this.orderRepository = orderRepository;
        this.problemCatalogRepository = problemCatalogRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional
    public WalletAccount getOrCreateWallet(DeliveryPartner partner) {
        return walletRepository.findByPartnerId(partner.getId())
                .orElseGet(() -> {
                    WalletAccount account = new WalletAccount();
                    account.setPartner(partner);
                    return walletRepository.save(account);
                });
    }

    /** Acquires a row-level PESSIMISTIC_WRITE lock before mutating partner wallet balances. */
    private WalletAccount lockOrCreateWallet(DeliveryPartner partner) {
        return walletRepository.findByPartnerIdForUpdate(partner.getId())
                .orElseGet(() -> {
                    WalletAccount account = new WalletAccount();
                    account.setPartner(partner);
                    walletRepository.saveAndFlush(account);
                    return walletRepository.findByPartnerIdForUpdate(partner.getId()).orElse(account);
                });
    }

    @Transactional
    public WalletDtos.WalletSummaryResponse getSummary(DeliveryPartner partner) {
        WalletAccount wallet = getOrCreateWallet(partner);

        BigDecimal basePay = BigDecimal.ZERO;
        BigDecimal incentives = BigDecimal.ZERO;
        BigDecimal timingBonuses = BigDecimal.ZERO;
        BigDecimal tips = BigDecimal.ZERO;
        BigDecimal issueCredits = BigDecimal.ZERO;
        BigDecimal issuePenalties = BigDecimal.ZERO;

        List<Object[]> earningAgg = earningRepository.summarizeComponentsSince(
                partner.getId(), LocalDateTime.now().minusYears(5));
        if (!earningAgg.isEmpty() && earningAgg.get(0) != null) {
            Object[] row = earningAgg.get(0);
            basePay = toBigDecimal(row[0]);
            incentives = toBigDecimal(row[1]);
            timingBonuses = toBigDecimal(row[2]);
        }

        for (Object[] row : txRepository.sumPartnerAdjustmentsByType(partner.getId())) {
            String txType = row[0] != null ? row[0].toString() : "";
            BigDecimal sum = toBigDecimal(row[1]);
            switch (txType) {
                case "TIP" -> tips = sum;
                case "ISSUE_REIMBURSEMENT" -> issueCredits = sum;
                case "ISSUE_PENALTY" -> issuePenalties = sum;
                default -> {}
            }
        }

        long beforeTime = orderRepository.countByAssignedPartnerIdAndTimingStatus(partner.getId(), TimingStatus.BEFORE_TIME);
        long onTime = orderRepository.countByAssignedPartnerIdAndTimingStatus(partner.getId(), TimingStatus.ON_TIME);
        long afterTime = orderRepository.countByAssignedPartnerIdAndTimingStatus(partner.getId(), TimingStatus.AFTER_TIME);

        BigDecimal netSalary = basePay
                .add(incentives)
                .add(timingBonuses)
                .add(tips)
                .add(issueCredits)
                .subtract(issuePenalties);

        WalletDtos.SalaryBreakdownResponse breakdown = new WalletDtos.SalaryBreakdownResponse(
                basePay, incentives, timingBonuses, tips, issueCredits, issuePenalties, netSalary,
                beforeTime, onTime, afterTime);

        return new WalletDtos.WalletSummaryResponse(
                wallet.getAvailableBalance(),
                wallet.getPendingBalance(),
                wallet.getTotalEarned(),
                wallet.getTotalDeductions(),
                wallet.getTotalWithdrawn(),
                wallet.getPayoutAccountLabel(),
                breakdown);
    }

    @Transactional(readOnly = true)
    public WalletDtos.PagedWalletTransactionsResponse getTransactions(
            Long partnerId, String query, LocalDate fromDate, LocalDate toDate, int page, int size) {
        LocalDateTime fromTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        String qPattern = (query != null && !query.isBlank()) ? "%" + query.trim().toLowerCase() + "%" : null;
        Page<WalletTransaction> result = txRepository.searchTransactions(
                partnerId, fromTime, toTime, qPattern,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<WalletDtos.WalletTransactionResponse> items = result.getContent().stream()
                .map(mapper::toWalletTransactionResponse)
                .toList();
        return new WalletDtos.PagedWalletTransactionsResponse(
                items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public WalletDtos.WalletTransactionResponse withdraw(DeliveryPartner partner, WalletDtos.WithdrawRequest request) {
        WalletAccount wallet = lockOrCreateWallet(partner);
        BigDecimal amount = request.amount();
        if (amount.compareTo(wallet.getAvailableBalance()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Insufficient wallet balance. Available balance is ₹" + wallet.getAvailableBalance());
        }

        BigDecimal newBalance = wallet.getAvailableBalance().subtract(amount);
        wallet.setAvailableBalance(newBalance);
        wallet.setTotalWithdrawn(wallet.getTotalWithdrawn().add(amount));
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setWallet(wallet);
        tx.setPartner(partner);
        tx.setTxReference("WDR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setTxType("WITHDRAWAL");
        tx.setDirection("DEBIT");
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setStatus("COMPLETED");
        tx.setDestination(request.destination().trim());
        tx.setDescription("Wallet withdrawal to " + request.destination().trim());
        tx.setOccurredAt(LocalDateTime.now());
        tx = txRepository.save(tx);

        notificationService.createNotification(
                partner.getUser(),
                null,
                NotificationCategory.PAYMENT,
                "Wallet Withdrawal Completed: ₹" + amount,
                "₹" + amount + " withdrawn to " + tx.getDestination() + ". Remaining balance: ₹" + newBalance);

        return mapper.toWalletTransactionResponse(tx);
    }

    @Transactional
    public WalletTransaction creditOrderEarning(
            DeliveryPartner partner, Order order, BigDecimal totalAmount, String description) {
        WalletAccount wallet = lockOrCreateWallet(partner);
        BigDecimal newBalance = wallet.getAvailableBalance().add(totalAmount);
        wallet.setAvailableBalance(newBalance);
        wallet.setTotalEarned(wallet.getTotalEarned().add(totalAmount));
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setWallet(wallet);
        tx.setPartner(partner);
        tx.setOrder(order);
        tx.setTxReference("ERN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setTxType("ORDER_EARNING");
        tx.setDirection("CREDIT");
        tx.setAmount(totalAmount);
        tx.setBalanceAfter(newBalance);
        tx.setStatus("COMPLETED");
        tx.setDescription(description);
        tx.setOccurredAt(LocalDateTime.now());
        return txRepository.save(tx);
    }

    @Transactional
    public void applyComplaintSalaryAdjustment(
            DeliveryPartner partner, Complaint complaint, SalaryImpactType impactType, BigDecimal amount) {
        if (impactType == null || impactType == SalaryImpactType.NONE
                || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        WalletAccount wallet = lockOrCreateWallet(partner);
        boolean isPenalty = impactType == SalaryImpactType.PENALTY;
        BigDecimal newBalance = isPenalty
                ? wallet.getAvailableBalance().subtract(amount).max(BigDecimal.ZERO)
                : wallet.getAvailableBalance().add(amount);

        wallet.setAvailableBalance(newBalance);
        if (isPenalty) {
            wallet.setTotalDeductions(wallet.getTotalDeductions().add(amount));
        } else {
            wallet.setTotalEarned(wallet.getTotalEarned().add(amount));
        }
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setWallet(wallet);
        tx.setPartner(partner);
        tx.setOrder(complaint.getOrder());
        tx.setComplaint(complaint);
        tx.setTxReference((isPenalty ? "PEN-" : "ADJ-") + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setTxType(isPenalty ? "ISSUE_PENALTY" : "ISSUE_REIMBURSEMENT");
        tx.setDirection(isPenalty ? "DEBIT" : "CREDIT");
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setStatus("COMPLETED");
        tx.setDescription((isPenalty ? "Issue penalty: " : "Issue reimbursement: ")
                + complaint.getProblem().getName() + " (" + complaint.getComplaintNumber() + ")");
        tx.setOccurredAt(LocalDateTime.now());
        txRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public WalletDtos.SalaryCalcResponse calculateSalary(WalletDtos.SalaryCalcRequest request) {
        BigDecimal base = request.baseOrderEarnings() != null ? request.baseOrderEarnings() : BigDecimal.ZERO;
        BigDecimal tips = request.tipsAmount() != null ? request.tipsAmount() : BigDecimal.ZERO;

        int beforeCount = request.beforeTimeCount() != null ? request.beforeTimeCount() : 0;
        int onTimeCount = request.onTimeCount() != null ? request.onTimeCount() : 0;
        int afterCount = request.afterTimeCount() != null ? request.afterTimeCount() : 0;

        // Before-time +₹15/order, On-time +₹10/order, After-time -₹10/order SLA adjustment
        BigDecimal timingAdjustment = BigDecimal.valueOf(beforeCount * 15L + onTimeCount * 10L - afterCount * 10L);

        BigDecimal issueCredits = BigDecimal.ZERO;
        BigDecimal issuePenalties = BigDecimal.ZERO;
        List<WalletDtos.SalaryCalcItem> appliedIssues = new ArrayList<>();

        if (request.selectedProblemIds() != null && !request.selectedProblemIds().isEmpty()) {
            List<ProblemCatalog> problems = problemCatalogRepository.findAllById(request.selectedProblemIds());
            for (ProblemCatalog p : problems) {
                if (p.getSalaryImpactType() == SalaryImpactType.CREDIT_ADJUSTMENT) {
                    issueCredits = issueCredits.add(p.getDefaultImpactAmount());
                } else if (p.getSalaryImpactType() == SalaryImpactType.PENALTY) {
                    issuePenalties = issuePenalties.add(p.getDefaultImpactAmount());
                }
                appliedIssues.add(new WalletDtos.SalaryCalcItem(
                        p.getId(), p.getName(), p.getCategory(), p.getSalaryImpactType().name(), p.getDefaultImpactAmount()));
            }
        }

        BigDecimal netSalary = base.add(timingAdjustment).add(tips).add(issueCredits).subtract(issuePenalties)
                .max(BigDecimal.ZERO);

        return new WalletDtos.SalaryCalcResponse(
                base, timingAdjustment, tips, issueCredits, issuePenalties, netSalary, appliedIssues);
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        return new BigDecimal(val.toString());
    }
}
