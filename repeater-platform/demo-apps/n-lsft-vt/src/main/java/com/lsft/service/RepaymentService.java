package com.lsft.service;

import com.lsft.entity.*;
import com.lsft.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RepaymentService {

    private final RepaymentRecordRepository repaymentRepo;
    private final LoanAccountRepository accountRepo;

    public List<RepaymentRecord> getAll(Long accountId, String status) {
        if (accountId != null) {
            return repaymentRepo.findByAccountIdOrderByPaymentDateDesc(accountId);
        } else if (status != null) {
            return repaymentRepo.findByStatus(RepaymentRecord.RepaymentStatus.valueOf(status));
        }
        return repaymentRepo.findAll();
    }

    public RepaymentRecord getById(Long id) {
        return repaymentRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Repayment not found: " + id));
    }

    @Transactional
    public RepaymentRecord record(Map<String, Object> body) {
        Long accountId = toLong(body.get("accountId"));
        LoanAccount account = accountRepo.findById(accountId)
            .orElseThrow(() -> new RuntimeException("Account not found: " + accountId));
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        BigDecimal monthlyRate = account.getAnnualInterestRate()
            .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);
        BigDecimal interestPart = account.getOutstandingPrincipal()
            .multiply(monthlyRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal principalPart = amount.subtract(interestPart).setScale(2, RoundingMode.HALF_UP);

        int nextPeriod = repaymentRepo.findByAccountIdOrderByPaymentDateDesc(accountId).size() + 1;

        RepaymentRecord rec = RepaymentRecord.builder()
            .account(account)
            .amount(amount)
            .principalPaid(principalPart)
            .interestPaid(interestPart)
            .paymentDate(LocalDate.now())
            .periodNumber(nextPeriod)
            .status(RepaymentRecord.RepaymentStatus.ON_TIME)
            .paymentMethod((String) body.getOrDefault("paymentMethod", "BANK_TRANSFER"))
            .build();
        repaymentRepo.save(rec);

        BigDecimal newOutstanding = account.getOutstandingPrincipal()
            .subtract(principalPart).setScale(2, RoundingMode.HALF_UP);
        if (newOutstanding.compareTo(BigDecimal.ZERO) < 0) newOutstanding = BigDecimal.ZERO;
        account.setOutstandingPrincipal(newOutstanding);
        accountRepo.save(account);
        return rec;
    }

    public List<RepaymentRecord> getByAccountId(Long accountId) {
        return repaymentRepo.findByAccountIdOrderByPaymentDateDesc(accountId);
    }

    public Map<String, Object> getStats() {
        long total = repaymentRepo.count();
        Double totalRepaid = repaymentRepo.sumTotalRepaid();
        Long onTimeCount = repaymentRepo.countOnTime();
        double onTimeRate = total > 0 ? (onTimeCount != null ? onTimeCount : 0L) * 100.0 / total : 0.0;
        Double avgAmt = repaymentRepo.avgRepaymentAmount();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRepayments", total);
        stats.put("totalAmountRepaid",
            totalRepaid != null ? BigDecimal.valueOf(totalRepaid).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        stats.put("onTimeRate", Math.round(onTimeRate * 100.0) / 100.0);
        stats.put("avgRepaymentAmount",
            avgAmt != null ? BigDecimal.valueOf(avgAmt).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        return stats;
    }

    private Long toLong(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        return Long.parseLong(v.toString());
    }
}
