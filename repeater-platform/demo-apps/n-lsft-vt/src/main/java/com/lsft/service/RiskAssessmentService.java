package com.lsft.service;

import com.lsft.entity.LoanApplication;
import com.lsft.entity.RiskAssessment;
import com.lsft.repository.RiskAssessmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RiskAssessmentService {

    private final RiskAssessmentRepository riskRepo;

    public List<RiskAssessment> getAll() {
        return riskRepo.findAll();
    }

    public RiskAssessment getById(Long id) {
        return riskRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Risk assessment not found: " + id));
    }

    public RiskAssessment getByApplicationId(Long applicationId) {
        return riskRepo.findByApplicationId(applicationId)
            .orElseThrow(() -> new RuntimeException("Risk assessment not found for application: " + applicationId));
    }

    /**
     * Pure calculation (not persisted). Returns risk level, recommended amount/rate.
     *
     * risk_score =
     *   (creditScore - 300) / 650 * 40        // credit score component (max 40)
     *   + (1 - DTI) * 30                       // DTI component (max 30)
     *   + min(monthlyIncome / 20000, 1) * 20   // income component (max 20)
     *   + employmentType component (10/6/3/5)  // employment (max 10)
     *
     * DTI = (existingMonthlyDebt + newMonthlyPayment) / monthlyIncome
     *
     * Risk grade: >=80=A, >=65=B, >=50=C, >=35=D, <35=E
     * Rate markup: A+0%, B+0.5%, C+1.5%, D+3.0%
     */
    public Map<String, Object> calculate(Map<String, Object> input) {
        double creditScore = toDouble(input.get("creditScore"));
        double monthlyIncome = toDouble(input.get("monthlyIncome"));
        double existingMonthlyDebt = toDouble(input.getOrDefault("existingMonthlyDebt", 0));
        double newMonthlyPayment = toDouble(input.getOrDefault("newMonthlyPayment", 0));
        String employmentType = (String) input.getOrDefault("employmentType", "EMPLOYED");
        double requestedAmount = toDouble(input.getOrDefault("requestedAmount", 0));
        double baseRate = toDouble(input.getOrDefault("baseRate", 0.0688));

        // BUG5: DTI omits newMonthlyPayment — only uses existing debt
        double dti = monthlyIncome > 0 ? existingMonthlyDebt / monthlyIncome : 1.0;

        // Credit score component (max 40)
        double creditComponent = Math.min((creditScore - 300.0) / 650.0, 1.0) * 40.0;

        // DTI component (max 30) — clamped so DTI > 1 doesn't go negative
        double dtiComponent = Math.max(0, (1.0 - dti)) * 30.0;

        // Income component (max 20)
        double incomeComponent = Math.min(monthlyIncome / 20000.0, 1.0) * 20.0;

        // Employment type component
        double employmentComponent;
        switch (employmentType) {
            case "EMPLOYED":      employmentComponent = 10.0; break;
            case "SELF_EMPLOYED": employmentComponent = 6.0;  break;
            case "UNEMPLOYED":    employmentComponent = 3.0;  break;
            default:              employmentComponent = 5.0;  break; // FREELANCE
        }

        double riskScore = creditComponent + dtiComponent + incomeComponent + employmentComponent;
        riskScore = Math.min(100.0, Math.max(0.0, riskScore));

        // Risk grade — BUG8: grade A threshold lowered to 75 (should be 80)
        String riskGrade;
        if (riskScore >= 75) riskGrade = "A";  // BUG8: was >= 80
        else if (riskScore >= 65) riskGrade = "B";
        else if (riskScore >= 50) riskGrade = "C";
        else if (riskScore >= 35) riskGrade = "D";
        else riskGrade = "E";

        // Rate markup
        double rateMarkup;
        switch (riskGrade) {
            case "A": rateMarkup = 0.000; break;
            case "B": rateMarkup = 0.050; break;  // BUG2: should be 0.005 (+0.5%), is 0.050 (+5%)
            case "C": rateMarkup = 0.015; break;  // +1.5%
            case "D": rateMarkup = 0.030; break;  // +3.0%
            default:  rateMarkup = 0.050; break;  // E grade
        }
        double recommendedRate = baseRate + rateMarkup;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("riskScore", BigDecimal.valueOf(riskScore).setScale(2, RoundingMode.HALF_UP));
        result.put("riskGrade", riskGrade);
        result.put("dtiRatio", BigDecimal.valueOf(dti).setScale(4, RoundingMode.HALF_UP));
        result.put("recommendedRate", BigDecimal.valueOf(recommendedRate).setScale(4, RoundingMode.HALF_UP));
        result.put("recommendedAmount", BigDecimal.valueOf(requestedAmount).setScale(2, RoundingMode.HALF_UP));
        result.put("creditComponent", BigDecimal.valueOf(creditComponent).setScale(2, RoundingMode.HALF_UP));
        result.put("dtiComponent", BigDecimal.valueOf(dtiComponent).setScale(2, RoundingMode.HALF_UP));
        result.put("incomeComponent", BigDecimal.valueOf(incomeComponent).setScale(2, RoundingMode.HALF_UP));
        result.put("employmentComponent", BigDecimal.valueOf(employmentComponent).setScale(2, RoundingMode.HALF_UP));
        return result;
    }

    public Map<String, Object> getStats() {
        List<Object[]> byGrade = riskRepo.countByGrade();
        Map<String, Long> gradeCount = new LinkedHashMap<>();
        for (Object[] row : byGrade) gradeCount.put(row[0].toString(), (Long) row[1]);
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalAssessments", riskRepo.count());
        stats.put("byGrade", gradeCount);
        stats.put("avgRiskScore", riskRepo.avgRiskScore());
        stats.put("fraudFlaggedCount", riskRepo.countFraudFlagged());
        return stats;
    }

    private double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Number) return ((Number) val).doubleValue();
        return Double.parseDouble(val.toString());
    }
}
