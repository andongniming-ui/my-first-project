package com.lsft.controller;

import com.lsft.entity.LoanAccount;
import com.lsft.entity.RepaymentSchedule;
import com.lsft.service.LoanAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class LoanAccountController {

    private final LoanAccountService accountService;

    @GetMapping("/api/accounts")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long customerId) {
        Page<LoanAccount> result = accountService.getAccounts(page, size, status, customerId);
        return ResponseEntity.ok(Map.of(
            "content", result.getContent(),
            "totalElements", result.getTotalElements(),
            "totalPages", result.getTotalPages(),
            "page", page,
            "size", size
        ));
    }

    @GetMapping("/api/accounts/{id}")
    public ResponseEntity<LoanAccount> getById(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    @GetMapping("/api/accounts/{id}/schedule")
    public ResponseEntity<List<RepaymentSchedule>> getSchedule(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getSchedule(id));
    }

    @GetMapping("/api/accounts/{id}/summary")
    public ResponseEntity<Map<String, Object>> summary(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountSummary(id));
    }

    @GetMapping("/api/customers/{customerId}/accounts")
    public ResponseEntity<List<LoanAccount>> getByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(accountService.getByCustomerId(customerId));
    }

    @GetMapping("/api/accounts/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(accountService.getStats());
    }
}
