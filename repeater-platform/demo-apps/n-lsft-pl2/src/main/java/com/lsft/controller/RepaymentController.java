package com.lsft.controller;

import com.lsft.entity.RepaymentRecord;
import com.lsft.service.RepaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class RepaymentController {

    private final RepaymentService repaymentService;

    @GetMapping("/api/repayments")
    public ResponseEntity<List<RepaymentRecord>> list(
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(repaymentService.getAll(accountId, status));
    }

    @PostMapping("/api/repayments")
    public ResponseEntity<RepaymentRecord> record(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(repaymentService.record(body));
    }

    @GetMapping("/api/repayments/{id}")
    public ResponseEntity<RepaymentRecord> getById(@PathVariable Long id) {
        return ResponseEntity.ok(repaymentService.getById(id));
    }

    @GetMapping("/api/accounts/{accountId}/repayments")
    public ResponseEntity<List<RepaymentRecord>> getByAccount(@PathVariable Long accountId) {
        return ResponseEntity.ok(repaymentService.getByAccountId(accountId));
    }

    @GetMapping("/api/repayments/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(repaymentService.getStats());
    }
}
