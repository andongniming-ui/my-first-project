package com.lsft.service;

import com.lsft.entity.Customer;
import com.lsft.entity.LoanAccount;
import com.lsft.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepo;
    private final LoanApplicationRepository applicationRepo;
    private final LoanAccountRepository accountRepo;

    public Page<Customer> getCustomers(int page, int size, String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (status != null) {
            return customerRepo.findByStatus(Customer.CustomerStatus.valueOf(status), pageable);
        }
        return customerRepo.findAll(pageable);
    }

    public Customer getById(Long id) {
        return customerRepo.findById(id)
            .orElseThrow(() -> new RuntimeException("Customer not found: " + id));
    }

    public Customer create(Customer customer) {
        return customerRepo.save(customer);
    }

    public Customer update(Long id, Customer updated) {
        Customer existing = getById(id);
        existing.setName(updated.getName());
        existing.setPhone(updated.getPhone());
        existing.setEmail(updated.getEmail());
        existing.setCreditScore(updated.getCreditScore());
        existing.setMonthlyIncome(updated.getMonthlyIncome());
        existing.setExistingMonthlyDebt(updated.getExistingMonthlyDebt());
        existing.setStatus(updated.getStatus());
        existing.setEmploymentType(updated.getEmploymentType());
        existing.setRiskGrade(updated.getRiskGrade());
        return customerRepo.save(existing);
    }

    public Map<String, Object> getCustomerSummary(Long customerId) {
        Customer customer = getById(customerId);
        List<LoanAccount> accounts = accountRepo.findAllByCustomerId(customerId);
        long activeLoans = accounts.stream()
            .filter(a -> a.getStatus() == LoanAccount.AccountStatus.ACTIVE)
            .count();
        BigDecimal totalOutstanding = accounts.stream()
            .filter(a -> a.getStatus() == LoanAccount.AccountStatus.ACTIVE
                      || a.getStatus() == LoanAccount.AccountStatus.OVERDUE)
            .map(LoanAccount::getOutstandingPrincipal)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("customerId", customerId);
        summary.put("name", customer.getName());
        summary.put("creditScore", customer.getCreditScore());
        summary.put("riskGrade", customer.getRiskGrade());
        summary.put("activeLoansCount", activeLoans);
        summary.put("totalOutstandingBalance", totalOutstanding.setScale(2, RoundingMode.HALF_UP));
        summary.put("monthlyIncome", customer.getMonthlyIncome());
        summary.put("status", customer.getStatus());
        return summary;
    }

    public List<Customer> search(String q) {
        return customerRepo.searchByNameOrPhone(q);
    }

    public Map<String, Object> getStats() {
        long total = customerRepo.count();
        long active = safeCount(customerRepo.countByStatus(Customer.CustomerStatus.ACTIVE));
        long blacklisted = safeCount(customerRepo.countByStatus(Customer.CustomerStatus.BLACKLISTED));
        long frozen = safeCount(customerRepo.countByStatus(Customer.CustomerStatus.FROZEN));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalCustomers", total);
        stats.put("activeCount", active);
        stats.put("blacklistedCount", blacklisted);
        stats.put("frozenCount", frozen);
        stats.put("avgCreditScore", customerRepo.avgCreditScore());
        stats.put("avgMonthlyIncome", customerRepo.avgMonthlyIncome());
        return stats;
    }

    private long safeCount(Long v) { return v == null ? 0L : v; }
}
