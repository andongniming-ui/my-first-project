package com.lsft.controller;

import com.lsft.entity.LoanProduct;
import com.lsft.service.LoanProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class LoanProductController {

    private final LoanProductService productService;

    @GetMapping
    public ResponseEntity<List<LoanProduct>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(productService.getProducts(type, status));
    }

    @PostMapping
    public ResponseEntity<LoanProduct> create(@RequestBody LoanProduct product) {
        return ResponseEntity.ok(productService.create(product));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanProduct> getById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LoanProduct> update(@PathVariable Long id, @RequestBody LoanProduct product) {
        return ResponseEntity.ok(productService.update(id, product));
    }

    @GetMapping("/{id}/calculate")
    public ResponseEntity<Map<String, Object>> calculate(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam int termMonths) {
        return ResponseEntity.ok(productService.calculateMonthlyPayment(id, amount, termMonths));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(productService.getStats());
    }
}
