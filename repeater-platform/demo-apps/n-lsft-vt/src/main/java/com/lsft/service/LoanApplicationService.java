package com.lsft.service;

import com.lsft.entity.*;
import com.lsft.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class LoanApplicationService {

    private final LoanApplicationRepository applicationRepo;
    private final CustomerRepository customerRepo;
    private final LoanProductRepository productRepo;
    private final RiskAssessmentRepository riskRepo;

    public Page<LoanApplication> getApplications(int page, int size, String status, Long customerId) {
        // BUG4: sort ASC (oldest first) instead of DESC (newest first)
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        if (status != null && customerId != null) {
            return applicationRepo.findByStatusAndCustomerId(
                LoanApplication.ApplicationStatus.valueOf(status), customerId, pageable);
        } else if (status != null) {
            return applicationRepo.findByStatus(
                LoanApplication.ApplicationStatus.valueOf(status), pageable);
        } else if (customerId != null) {
            return applicationRepo.findByCustomerId(customerId, pageable);
        }
        return applicationRepo.findAll(pageable);
    }

    @Transactional
    public LoanApplication create(Map<String, Object> body) {
        Long customerId = toLong(body.get("customerId"));
        Long productId = toLong(body.get("productId"));
        Customer customer = customerRepo.findById(customerId)
            .orElseThrow(() -> new RuntimeException("Customer not found: " + customerId));
        LoanProduct product = productRepo.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found: " + productId));
        LoanApplication app = LoanApplication.builder()
            .customer(customer)
            .product(product)
            .requestedAmount(new java.math.BigDecimal(body.get("requestedAmount").toString()))
            .termMonths(Integer.parseInt(body.get("termMonths").toString()))
            .purpose((String) body.getOrDefault("purpose", ""))
            .status(LoanApplication.ApplicationStatus.SUBMITTED)
            .submittedAt(java.time.LocalDateTime.now())
            .build();
        return applicationRepo.save(app);
    }

    public LoanApplication getById(Long id) {
        return applicationRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Application not found: " + id));
    }

    @Transactional
    public LoanApplication updateStatus(Long id, Map<String, Object> body) {
        LoanApplication app = getById(id);
        String newStatus = (String) body.get("status");
        app.setStatus(LoanApplication.ApplicationStatus.valueOf(newStatus));
        if ("APPROVED".equals(newStatus) || "DISBURSED".equals(newStatus)) {
            if (body.containsKey("approvedAmount")) {
                app.setApprovedAmount(new java.math.BigDecimal(body.get("approvedAmount").toString()));
            }
            if (body.containsKey("approvedRate")) {
                app.setApprovedRate(new java.math.BigDecimal(body.get("approvedRate").toString()));
            }
            app.setDecidedAt(java.time.LocalDateTime.now());
        }
        if ("REJECTED".equals(newStatus)) {
            app.setRejectionReason((String) body.getOrDefault("rejectionReason", ""));
            app.setDecidedAt(java.time.LocalDateTime.now());
        }
        return applicationRepo.save(app);
    }

    @Transactional
    public void cancel(Long id) {
        LoanApplication app = getById(id);
        if (app.getStatus() != LoanApplication.ApplicationStatus.DRAFT &&
            app.getStatus() != LoanApplication.ApplicationStatus.SUBMITTED) {
            throw new RuntimeException("Cannot cancel application in status: " + app.getStatus());
        }
        app.setStatus(LoanApplication.ApplicationStatus.CANCELLED);
        applicationRepo.save(app);
    }

    public List<LoanApplication> getByCustomerId(Long customerId) {
        return applicationRepo.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /**
     * Application stats with correct approval rate.
     * approvalRate = (APPROVED + DISBURSED) / (APPROVED + DISBURSED + REJECTED) * 100
     */
    public Map<String, Object> getStats() {
        long draft = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.DRAFT));
        long submitted = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.SUBMITTED));
        long underReview = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.UNDER_REVIEW));
        long approved = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.APPROVED));
        long rejected = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.REJECTED));
        long disbursed = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.DISBURSED));
        long cancelled = safeCount(applicationRepo.countByStatus(LoanApplication.ApplicationStatus.CANCELLED));

        // BUG7: denominator uses ALL applications instead of only decided ones
        long decidedTotal = approved + disbursed + rejected;
        long allTotal = draft + submitted + underReview + approved + rejected + disbursed + cancelled;
        double approvalRate = allTotal > 0 ? (approved + disbursed) * 100.0 / allTotal : 0.0;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", applicationRepo.count());
        stats.put("byStatus", Map.of(
            "DRAFT", draft, "SUBMITTED", submitted, "UNDER_REVIEW", underReview,
            "APPROVED", approved, "REJECTED", rejected, "DISBURSED", disbursed, "CANCELLED", cancelled));
        stats.put("approvalRate", Math.round(approvalRate * 100.0) / 100.0);
        stats.put("avgApprovedAmount", applicationRepo.avgApprovedAmount());
        return stats;
    }

    private long safeCount(Long v) { return v == null ? 0L : v; }
    private Long toLong(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        return Long.parseLong(v.toString());
    }
}
