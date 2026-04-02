package com.lsft.service;

import com.lsft.entity.*;
import com.lsft.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class LoanAccountService {

    private final LoanAccountRepository accountRepo;
    private final RepaymentScheduleRepository scheduleRepo;
    private final RepaymentRecordRepository repaymentRepo;

    public Page<LoanAccount> getAccounts(int page, int size, String status, Long customerId) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (status != null && customerId != null) {
            return accountRepo.findByStatusAndCustomerId(
                LoanAccount.AccountStatus.valueOf(status), customerId, pageable);
        } else if (status != null) {
            return accountRepo.findByStatus(LoanAccount.AccountStatus.valueOf(status), pageable);
        } else if (customerId != null) {
            return accountRepo.findByCustomerId(customerId, pageable);
        }
        return accountRepo.findAll(pageable);
    }

    public LoanAccount getById(Long id) {
        return accountRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Account not found: " + id));
    }

    public List<RepaymentSchedule> getSchedule(Long accountId) {
        return scheduleRepo.findByAccountIdOrderByPeriodNumber(accountId);
    }

    /**
     * Account summary with correct amortization:
     * - totalInterestPaid: sum of interestPaid from RepaymentRecords
     * - outstandingPrincipal: from account entity
     * - remainingPeriods: termMonths - paid periods
     */
    public Map<String, Object> getAccountSummary(Long accountId) {
        LoanAccount account = getById(accountId);
        List<RepaymentRecord> records = repaymentRepo.findByAccountIdOrderByPaymentDateDesc(accountId);

        BigDecimal totalPrincipalPaid = records.stream()
            .map(r -> r.getPrincipalPaid() != null ? r.getPrincipalPaid() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalInterestPaid = records.stream()
            .map(r -> r.getInterestPaid() != null ? r.getInterestPaid() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAmountPaid = records.stream()
            .map(r -> r.getAmount() != null ? r.getAmount() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        int paidPeriods = records.size();
        int remainingPeriods = account.getTermMonths() - paidPeriods;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("accountId", accountId);
        summary.put("principalAmount", account.getPrincipalAmount());
        summary.put("outstandingPrincipal", account.getOutstandingPrincipal());
        summary.put("monthlyPayment", account.getMonthlyPayment());
        summary.put("totalAmountPaid", totalAmountPaid.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalPrincipalPaid", totalPrincipalPaid.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalInterestPaid", totalInterestPaid.setScale(2, RoundingMode.HALF_UP));  // Bug6 target field
        summary.put("paidPeriods", paidPeriods);
        summary.put("remainingPeriods", Math.max(0, remainingPeriods));
        summary.put("termMonths", account.getTermMonths());
        summary.put("annualInterestRate", account.getAnnualInterestRate());
        summary.put("status", account.getStatus());
        summary.put("startDate", account.getStartDate());
        summary.put("endDate", account.getEndDate());
        return summary;
    }

    public List<LoanAccount> getByCustomerId(Long customerId) {
        return accountRepo.findAllByCustomerId(customerId);
    }

    /**
     * Portfolio stats with correct denominator for avgOutstanding:
     * avgOutstanding = totalOutstanding / ALL account count (not just ACTIVE)
     */
    public Map<String, Object> getStats() {
        long total = accountRepo.count();
        Double sumOutstanding = accountRepo.sumOutstandingPrincipal();
        long overdueCount = safeCount(accountRepo.countOverdue());

        // avgOutstanding uses ALL accounts as denominator (Bug10 target)
        double avgOutstanding = total > 0 && sumOutstanding != null ? sumOutstanding / total : 0.0;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalAccounts", total);
        stats.put("overdueCount", overdueCount);
        stats.put("totalOutstandingPrincipal",
            sumOutstanding != null ? BigDecimal.valueOf(sumOutstanding).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        stats.put("avgOutstandingPrincipal",
            BigDecimal.valueOf(avgOutstanding).setScale(2, RoundingMode.HALF_UP));
        stats.put("activeCount", safeCount(accountRepo.countByStatus(LoanAccount.AccountStatus.ACTIVE)));
        return stats;
    }

    private long safeCount(Long v) { return v == null ? 0L : v; }
}
