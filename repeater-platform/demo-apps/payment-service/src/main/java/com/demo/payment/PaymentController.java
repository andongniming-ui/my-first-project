package com.demo.payment;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final Map<String, Payment> paymentMap = new ConcurrentHashMap<>();
    private final Map<String, Refund> refundMap = new ConcurrentHashMap<>();
    private final AtomicLong paymentIdGenerator = new AtomicLong(1000);
    private final AtomicLong refundIdGenerator = new AtomicLong(2000);
    
    @Autowired
    private RestTemplate restTemplate;
    
    // 初始化测试数据
    public PaymentController() {
        // 初始化支付数据
        paymentMap.put("PAY1001", new Payment("PAY1001", "order-1001", "user-001", 9999.99, "CREDIT_CARD", "COMPLETED", "2026-01-01 10:00:00"));
        paymentMap.put("PAY1002", new Payment("PAY1002", "order-1002", "user-002", 5999.99, "ALIPAY", "COMPLETED", "2026-01-02 11:30:00"));
        paymentMap.put("PAY1003", new Payment("PAY1003", "order-1003", "user-001", 1999.99, "WECHAT_PAY", "PENDING", "2026-01-03 14:20:00"));
        
        // 初始化退款数据
        refundMap.put("REF2001", new Refund("REF2001", "PAY1001", "order-1001", 9999.99, "REFUNDED", "2026-01-04 09:00:00", "Customer changed mind"));
    }
    
    // 创建支付
    @PostMapping
    public Payment createPayment(@RequestBody PaymentRequest request) {
        String paymentId = "PAY" + paymentIdGenerator.incrementAndGet();
        Payment payment = new Payment(
            paymentId,
            request.getOrderId(),
            request.getUserId(),
            request.getAmount(),
            request.getPaymentMethod(),
            "PENDING",
            java.time.LocalDateTime.now().toString()
        );
        paymentMap.put(paymentId, payment);
        return payment;
    }
    
    // 处理支付
    @PostMapping("/{paymentId}/process")
    public Payment processPayment(@PathVariable String paymentId) {
        Payment payment = paymentMap.get(paymentId);
        if (payment != null) {
            // 模拟支付处理
            try {
                Thread.sleep(1000); // 模拟支付处理时间
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            payment.setStatus("COMPLETED");
            paymentMap.put(paymentId, payment);
        }
        return payment;
    }
    
    // 取消支付
    @PostMapping("/{paymentId}/cancel")
    public Payment cancelPayment(@PathVariable String paymentId) {
        Payment payment = paymentMap.get(paymentId);
        if (payment != null && payment.getStatus().equals("PENDING")) {
            payment.setStatus("CANCELLED");
            paymentMap.put(paymentId, payment);
        }
        return payment;
    }
    
    // 查询支付详情
    @GetMapping("/{paymentId}")
    public Payment getPayment(@PathVariable String paymentId) {
        return paymentMap.get(paymentId);
    }
    
    // 查询用户支付记录
    @GetMapping("/user/{userId}")
    public List<Payment> getUserPayments(@PathVariable String userId) {
        return paymentMap.values().stream()
                .filter(p -> p.getUserId().equals(userId))
                .collect(Collectors.toList());
    }
    
    // 查询订单支付记录
    @GetMapping("/order/{orderId}")
    public Payment getOrderPayment(@PathVariable String orderId) {
        return paymentMap.values().stream()
                .filter(p -> p.getOrderId().equals(orderId))
                .findFirst()
                .orElse(null);
    }
    
    // 发起退款
    @PostMapping("/{paymentId}/refund")
    public Refund createRefund(@PathVariable String paymentId, @RequestBody RefundRequest request) {
        Payment payment = paymentMap.get(paymentId);
        if (payment == null || !payment.getStatus().equals("COMPLETED")) {
            return null;
        }
        
        String refundId = "REF" + refundIdGenerator.incrementAndGet();
        Refund refund = new Refund(
            refundId,
            paymentId,
            payment.getOrderId(),
            request.getAmount(),
            "PENDING",
            java.time.LocalDateTime.now().toString(),
            request.getReason()
        );
        refundMap.put(refundId, refund);
        return refund;
    }
    
    // 处理退款
    @PostMapping("/refunds/{refundId}/process")
    public Refund processRefund(@PathVariable String refundId) {
        Refund refund = refundMap.get(refundId);
        if (refund != null) {
            // 模拟退款处理
            try {
                Thread.sleep(1500); // 模拟退款处理时间
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            refund.setStatus("REFUNDED");
            refundMap.put(refundId, refund);
            
            // 更新支付状态
            Payment payment = paymentMap.get(refund.getPaymentId());
            if (payment != null) {
                payment.setStatus("REFUNDED");
                paymentMap.put(payment.getPaymentId(), payment);
            }
        }
        return refund;
    }
    
    // 查询退款详情
    @GetMapping("/refunds/{refundId}")
    public Refund getRefund(@PathVariable String refundId) {
        return refundMap.get(refundId);
    }
    
    // 查询支付的退款记录
    @GetMapping("/{paymentId}/refunds")
    public List<Refund> getPaymentRefunds(@PathVariable String paymentId) {
        return refundMap.values().stream()
                .filter(r -> r.getPaymentId().equals(paymentId))
                .collect(Collectors.toList());
    }
    
    // 支付统计
    @GetMapping("/stats")
    public PaymentStats getPaymentStats() {
        int totalPayments = paymentMap.size();
        double totalAmount = paymentMap.values().stream()
                .mapToDouble(Payment::getAmount)
                .sum();
        long completedPayments = paymentMap.values().stream()
                .filter(p -> p.getStatus().equals("COMPLETED"))
                .count();
        long refundedPayments = paymentMap.values().stream()
                .filter(p -> p.getStatus().equals("REFUNDED"))
                .count();
        
        return new PaymentStats(totalPayments, totalAmount, completedPayments, refundedPayments);
    }
    
    // 内部类：支付模型
    static class Payment {
        private String paymentId;
        private String orderId;
        private String userId;
        private double amount;
        private String paymentMethod;
        private String status;
        private String createTime;
        
        public Payment() {}
        
        public Payment(String paymentId, String orderId, String userId, double amount, String paymentMethod, String status, String createTime) {
            this.paymentId = paymentId;
            this.orderId = orderId;
            this.userId = userId;
            this.amount = amount;
            this.paymentMethod = paymentMethod;
            this.status = status;
            this.createTime = createTime;
        }
        
        // Getters and Setters
        public String getPaymentId() { return paymentId; }
        public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCreateTime() { return createTime; }
        public void setCreateTime(String createTime) { this.createTime = createTime; }
    }
    
    // 内部类：退款模型
    static class Refund {
        private String refundId;
        private String paymentId;
        private String orderId;
        private double amount;
        private String status;
        private String createTime;
        private String reason;
        
        public Refund() {}
        
        public Refund(String refundId, String paymentId, String orderId, double amount, String status, String createTime, String reason) {
            this.refundId = refundId;
            this.paymentId = paymentId;
            this.orderId = orderId;
            this.amount = amount;
            this.status = status;
            this.createTime = createTime;
            this.reason = reason;
        }
        
        // Getters and Setters
        public String getRefundId() { return refundId; }
        public void setRefundId(String refundId) { this.refundId = refundId; }
        public String getPaymentId() { return paymentId; }
        public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCreateTime() { return createTime; }
        public void setCreateTime(String createTime) { this.createTime = createTime; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
    
    // 内部类：支付请求模型
    static class PaymentRequest {
        private String orderId;
        private String userId;
        private double amount;
        private String paymentMethod;
        
        // Getters and Setters
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    }
    
    // 内部类：退款请求模型
    static class RefundRequest {
        private double amount;
        private String reason;
        
        // Getters and Setters
        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
    
    // 内部类：支付统计模型
    static class PaymentStats {
        private int totalPayments;
        private double totalAmount;
        private long completedPayments;
        private long refundedPayments;
        
        public PaymentStats() {}
        
        public PaymentStats(int totalPayments, double totalAmount, long completedPayments, long refundedPayments) {
            this.totalPayments = totalPayments;
            this.totalAmount = totalAmount;
            this.completedPayments = completedPayments;
            this.refundedPayments = refundedPayments;
        }
        
        // Getters and Setters
        public int getTotalPayments() { return totalPayments; }
        public void setTotalPayments(int totalPayments) { this.totalPayments = totalPayments; }
        public double getTotalAmount() { return totalAmount; }
        public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
        public long getCompletedPayments() { return completedPayments; }
        public void setCompletedPayments(long completedPayments) { this.completedPayments = completedPayments; }
        public long getRefundedPayments() { return refundedPayments; }
        public void setRefundedPayments(long refundedPayments) { this.refundedPayments = refundedPayments; }
    }
}