package com.lsft.controller;

import com.lsft.entity.LoanApplication;
import com.lsft.entity.RiskAssessment;
import com.lsft.service.LoanApplicationService;
import com.lsft.service.RiskAssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class LoanApplicationController {

    private final LoanApplicationService applicationService;
    private final RiskAssessmentService riskService;

    @GetMapping("/api/applications")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long customerId) {
        Page<LoanApplication> result = applicationService.getApplications(page, size, status, customerId);
        return ResponseEntity.ok(Map.of(
            "content", result.getContent(),
            "totalElements", result.getTotalElements(),
            "totalPages", result.getTotalPages(),
            "page", page,
            "size", size
        ));
    }

    @PostMapping("/api/applications")
    public ResponseEntity<LoanApplication> create(@RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(applicationService.create(body));
    }

    @GetMapping("/api/applications/{id}")
    public ResponseEntity<LoanApplication> getById(@PathVariable Long id) {
        return ResponseEntity.ok(applicationService.getById(id));
    }

    @PutMapping("/api/applications/{id}/status")
    public ResponseEntity<LoanApplication> updateStatus(
            @PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(applicationService.updateStatus(id, body));
    }

    @DeleteMapping("/api/applications/{id}")
    public ResponseEntity<Map<String, Object>> cancel(@PathVariable Long id) {
        applicationService.cancel(id);
        return ResponseEntity.ok(Map.of("message", "Application cancelled", "id", id));
    }

    @GetMapping("/api/applications/{id}/risk")
    public ResponseEntity<RiskAssessment> getRisk(@PathVariable Long id) {
        return ResponseEntity.ok(riskService.getByApplicationId(id));
    }

    @GetMapping("/api/customers/{customerId}/applications")
    public ResponseEntity<List<LoanApplication>> getByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(applicationService.getByCustomerId(customerId));
    }

    @GetMapping("/api/applications/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(applicationService.getStats());
    }
}
