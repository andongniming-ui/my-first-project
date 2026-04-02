package com.lsft.controller;

import com.lsft.entity.RiskAssessment;
import com.lsft.service.RiskAssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
public class RiskController {

    private final RiskAssessmentService riskService;

    @GetMapping("/assessments")
    public ResponseEntity<List<RiskAssessment>> getAll() {
        return ResponseEntity.ok(riskService.getAll());
    }

    @GetMapping("/assessments/{id}")
    public ResponseEntity<RiskAssessment> getById(@PathVariable Long id) {
        return ResponseEntity.ok(riskService.getById(id));
    }

    @PostMapping("/calculate")
    public ResponseEntity<Map<String, Object>> calculate(@RequestBody Map<String, Object> input) {
        return ResponseEntity.ok(riskService.calculate(input));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(riskService.getStats());
    }
}
