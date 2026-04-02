package com.lsft.service;

import com.lsft.entity.LoanProduct;
import com.lsft.repository.LoanProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class LoanProductService {

    private final LoanProductRepository productRepo;

    public List<LoanProduct> getProducts(String type, String status) {
        if (type != null && status != null) {
            return productRepo.findByTypeAndStatus(
                LoanProduct.ProductType.valueOf(type),
                LoanProduct.ProductStatus.valueOf(status));
        } else if (type != null) {
            return productRepo.findByType(LoanProduct.ProductType.valueOf(type));
        } else if (status != null) {
            return productRepo.findByStatus(LoanProduct.ProductStatus.valueOf(status));
        }
        return productRepo.findAll();
    }

    public LoanProduct getById(Long id) {
        return productRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Product not found: " + id));
    }

    public LoanProduct create(LoanProduct product) {
        return productRepo.save(product);
    }

    public LoanProduct update(Long id, LoanProduct updated) {
        LoanProduct existing = getById(id);
        existing.setName(updated.getName());
        existing.setAnnualInterestRate(updated.getAnnualInterestRate());
        existing.setMinAmount(updated.getMinAmount());
        existing.setMaxAmount(updated.getMaxAmount());
        existing.setMinTermMonths(updated.getMinTermMonths());
        existing.setMaxTermMonths(updated.getMaxTermMonths());
        existing.setStatus(updated.getStatus());
        existing.setDescription(updated.getDescription());
        return productRepo.save(existing);
    }

    /**
     * Calculate monthly EMI payment.
     * Formula: EMI = P * r * (1+r)^n / ((1+r)^n - 1)
     * where r = annualRate / 12 (monthly rate)
     */
    public Map<String, Object> calculateMonthlyPayment(Long productId, BigDecimal amount, int termMonths) {
        LoanProduct product = getById(productId);
        double r = product.getAnnualInterestRate().doubleValue() / 12.0;  // monthly rate
        double annualRate = product.getAnnualInterestRate().doubleValue();
        double n = termMonths;
        double p = amount.doubleValue();
        double emi;
        if (r == 0) {
            emi = p / n;
        } else {
            // BUG1: exponent base uses annualRate instead of monthlyRate r
            emi = p * r * Math.pow(1 + annualRate, n) / (Math.pow(1 + annualRate, n) - 1);
        }
        double totalPayment = emi * n;
        double totalInterest = totalPayment - p;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productId", productId);
        result.put("productName", product.getName());
        result.put("amount", amount);
        result.put("termMonths", termMonths);
        result.put("annualInterestRate", product.getAnnualInterestRate());
        result.put("monthlyPayment", BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP));
        result.put("totalPayment", BigDecimal.valueOf(totalPayment).setScale(2, RoundingMode.HALF_UP));
        result.put("totalInterest", BigDecimal.valueOf(totalInterest).setScale(2, RoundingMode.HALF_UP));
        return result;
    }

    public Map<String, Object> getStats() {
        List<Object[]> byType = productRepo.countByType();
        List<Object[]> byStatus = productRepo.countByStatus();
        Map<String, Long> typeCount = new LinkedHashMap<>();
        for (Object[] row : byType) typeCount.put(row[0].toString(), (Long) row[1]);
        Map<String, Long> statusCount = new LinkedHashMap<>();
        for (Object[] row : byStatus) statusCount.put(row[0].toString(), (Long) row[1]);
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalProducts", productRepo.count());
        stats.put("byType", typeCount);
        stats.put("byStatus", statusCount);
        return stats;
    }
}
