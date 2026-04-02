package com.demo.order;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final Map<Long, Map<String, Object>> store = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(1000);

    // 预置一些测试数据
    public OrderController() {
        addSample(1001L, "user-001", "LAPTOP", 1, 5999.00, "PAID");
        addSample(1002L, "user-002", "PHONE", 2, 3499.00, "PENDING");
        addSample(1003L, "user-001", "HEADPHONE", 1, 899.00, "SHIPPED");
    }

    private void addSample(Long id, String userId, String productName, int qty, double price, String status) {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderId", id);
        order.put("userId", userId);
        order.put("productName", productName);
        order.put("quantity", qty);
        order.put("price", price);
        order.put("totalAmount", qty * price);
        order.put("status", status);
        order.put("createdAt", "2026-03-20T10:00:00");
        store.put(id, order);
        if (id > idGen.get()) idGen.set(id);
    }

    /**
     * GET /api/orders  - 查询订单列表
     * 支持 ?userId=xxx 过滤
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listOrders(
            @RequestParam(required = false) String userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        List<Map<String, Object>> orders = new ArrayList<>(store.values());
        if (userId != null && !userId.isEmpty()) {
            orders.removeIf(o -> !userId.equals(o.get("userId")));
        }
        // 简单分页
        int total = orders.size();
        int from = (page - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        List<Map<String, Object>> paged = from < total ? orders.subList(from, to) : Collections.emptyList();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "success");
        resp.put("data", paged);
        resp.put("total", total);
        resp.put("page", page);
        resp.put("pageSize", pageSize);
        return ResponseEntity.ok(resp);
    }

    /**
     * GET /api/orders/{orderId}  - 查询单个订单
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrder(@PathVariable Long orderId) {
        Map<String, Object> order = store.get(orderId);
        if (order == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 404);
            err.put("message", "Order not found: " + orderId);
            return ResponseEntity.status(404).body(err);
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "success");
        resp.put("data", order);
        return ResponseEntity.ok(resp);
    }

    /**
     * POST /api/orders  - 创建订单
     * Body: { "userId": "xxx", "productName": "xxx", "quantity": 1, "price": 100.0 }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Map<String, Object> body) {
        long newId = idGen.incrementAndGet();
        String userId = (String) body.getOrDefault("userId", "anonymous");
        String productName = (String) body.getOrDefault("productName", "UNKNOWN");
        int quantity = ((Number) body.getOrDefault("quantity", 1)).intValue();
        double price = ((Number) body.getOrDefault("price", 0.0)).doubleValue();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderId", newId);
        order.put("userId", userId);
        order.put("productName", productName);
        order.put("quantity", quantity);
        order.put("price", price);
        order.put("totalAmount", quantity * price);
        order.put("status", "PENDING");
        order.put("createdAt", LocalDateTime.now().toString());
        store.put(newId, order);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "Order created");
        resp.put("data", order);
        return ResponseEntity.status(201).body(resp);
    }

    /**
     * PUT /api/orders/{orderId}/status  - 更新订单状态
     * Body: { "status": "PAID" }
     */
    @PutMapping("/{orderId}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @PathVariable Long orderId, @RequestBody Map<String, Object> body) {
        Map<String, Object> order = store.get(orderId);
        if (order == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 404);
            err.put("message", "Order not found: " + orderId);
            return ResponseEntity.status(404).body(err);
        }
        String newStatus = (String) body.getOrDefault("status", "PENDING");
        order.put("status", newStatus);
        order.put("updatedAt", LocalDateTime.now().toString());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "Status updated");
        resp.put("data", order);
        return ResponseEntity.ok(resp);
    }

    /**
     * DELETE /api/orders/{orderId}  - 删除订单
     */
    @DeleteMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> deleteOrder(@PathVariable Long orderId) {
        Map<String, Object> removed = store.remove(orderId);
        Map<String, Object> resp = new LinkedHashMap<>();
        if (removed == null) {
            resp.put("code", 404);
            resp.put("message", "Order not found: " + orderId);
            return ResponseEntity.status(404).body(resp);
        }
        resp.put("code", 0);
        resp.put("message", "Order deleted");
        return ResponseEntity.ok(resp);
    }

    /**
     * GET /api/orders/stats  - 汇总统计
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        long total = store.size();
        long paid = store.values().stream().filter(o -> "PAID".equals(o.get("status"))).count();
        long pending = store.values().stream().filter(o -> "PENDING".equals(o.get("status"))).count();
        long shipped = store.values().stream().filter(o -> "SHIPPED".equals(o.get("status"))).count();
        double totalAmount = store.values().stream()
                .mapToDouble(o -> ((Number) o.get("totalAmount")).doubleValue()).sum();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalOrders", total);
        data.put("paidOrders", paid);
        data.put("pendingOrders", pending);
        data.put("shippedOrders", shipped);
        data.put("totalAmount", totalAmount);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "success");
        resp.put("data", data);
        return ResponseEntity.ok(resp);
    }
}
