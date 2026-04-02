package com.demo.inventory;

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
@RequestMapping("/api/inventory")
public class InventoryController {
    private final Map<String, InventoryItem> inventoryMap = new ConcurrentHashMap<>();
    private final Map<String, List<InventoryTransaction>> transactionMap = new ConcurrentHashMap<>();
    private final AtomicLong transactionIdGenerator = new AtomicLong(3000);
    
    @Autowired
    private RestTemplate restTemplate;
    
    // 初始化测试数据
    public InventoryController() {
        // 初始化库存数据
        inventoryMap.put("P001", new InventoryItem("P001", "Laptop Pro", 100, 20, 5));
        inventoryMap.put("P002", new InventoryItem("P002", "Smartphone X", 200, 30, 10));
        inventoryMap.put("P003", new InventoryItem("P003", "Wireless Headphones", 150, 25, 8));
        inventoryMap.put("P004", new InventoryItem("P004", "Smart Watch", 300, 40, 15));
        inventoryMap.put("P005", new InventoryItem("P005", "Bluetooth Speaker", 250, 35, 12));
        
        // 初始化库存交易记录
        List<InventoryTransaction> transactionsP001 = new ArrayList<>();
        transactionsP001.add(new InventoryTransaction("TRX3001", "P001", "IN", 50, "2026-01-01 09:00:00", "Initial stock"));
        transactionsP001.add(new InventoryTransaction("TRX3002", "P001", "OUT", 10, "2026-01-02 10:30:00", "Order #1001"));
        transactionsP001.add(new InventoryTransaction("TRX3003", "P001", "OUT", 5, "2026-01-03 14:20:00", "Order #1002"));
        transactionMap.put("P001", transactionsP001);
        
        List<InventoryTransaction> transactionsP002 = new ArrayList<>();
        transactionsP002.add(new InventoryTransaction("TRX3004", "P002", "IN", 100, "2026-01-01 09:00:00", "Initial stock"));
        transactionsP002.add(new InventoryTransaction("TRX3005", "P002", "IN", 100, "2026-01-02 11:00:00", "Restock"));
        transactionsP002.add(new InventoryTransaction("TRX3006", "P002", "OUT", 15, "2026-01-03 15:30:00", "Order #1003"));
        transactionMap.put("P002", transactionsP002);
    }
    
    // 查询库存列表
    @GetMapping
    public List<InventoryItem> getInventory(@RequestParam(required = false) String productId, 
                                           @RequestParam(required = false) String status) {
        List<InventoryItem> result = new ArrayList<>(inventoryMap.values());
        
        if (productId != null) {
            result = result.stream().filter(item -> item.getProductId().equals(productId)).collect(Collectors.toList());
        }
        
        if (status != null) {
            if (status.equals("LOW")) {
                result = result.stream().filter(item -> item.getQuantity() <= item.getMinThreshold()).collect(Collectors.toList());
            } else if (status.equals("NORMAL")) {
                result = result.stream().filter(item -> item.getQuantity() > item.getMinThreshold() && item.getQuantity() <= item.getMaxThreshold()).collect(Collectors.toList());
            } else if (status.equals("OVERSTOCK")) {
                result = result.stream().filter(item -> item.getQuantity() > item.getMaxThreshold()).collect(Collectors.toList());
            }
        }
        
        return result;
    }
    
    // 查询单个商品库存
    @GetMapping("/{productId}")
    public InventoryItem getInventoryItem(@PathVariable String productId) {
        return inventoryMap.get(productId);
    }
    
    // 更新库存
    @PutMapping("/{productId}")
    public InventoryItem updateInventory(@PathVariable String productId, @RequestParam int quantity, @RequestParam String type, @RequestParam String reason) {
        InventoryItem item = inventoryMap.get(productId);
        if (item != null) {
            int newQuantity;
            if (type.equals("IN")) {
                newQuantity = item.getQuantity() + quantity;
            } else if (type.equals("OUT")) {
                if (item.getQuantity() < quantity) {
                    throw new IllegalArgumentException("Insufficient stock");
                }
                newQuantity = item.getQuantity() - quantity;
            } else {
                throw new IllegalArgumentException("Invalid transaction type");
            }
            
            item.setQuantity(newQuantity);
            inventoryMap.put(productId, item);
            
            // 记录交易
            recordTransaction(productId, type, quantity, reason);
        }
        return item;
    }
    
    // 批量更新库存
    @PostMapping("/batch")
    public List<InventoryItem> batchUpdateInventory(@RequestBody List<BatchInventoryRequest> requests) {
        List<InventoryItem> updatedItems = new ArrayList<>();
        
        for (BatchInventoryRequest request : requests) {
            InventoryItem item = updateInventory(request.getProductId(), request.getQuantity(), request.getType(), request.getReason());
            if (item != null) {
                updatedItems.add(item);
            }
        }
        
        return updatedItems;
    }
    
    // 预留库存
    @PostMapping("/{productId}/reserve")
    public InventoryReservation reserveInventory(@PathVariable String productId, @RequestParam int quantity, @RequestParam String orderId) {
        InventoryItem item = inventoryMap.get(productId);
        if (item == null) {
            throw new IllegalArgumentException("Product not found");
        }
        
        if (item.getQuantity() < quantity) {
            throw new IllegalArgumentException("Insufficient stock");
        }
        
        // 减少库存
        item.setQuantity(item.getQuantity() - quantity);
        inventoryMap.put(productId, item);
        
        // 记录交易
        recordTransaction(productId, "OUT", quantity, "Reserve for order " + orderId);
        
        return new InventoryReservation(productId, orderId, quantity, java.time.LocalDateTime.now().toString());
    }
    
    // 释放预留库存
    @PostMapping("/{productId}/release")
    public InventoryItem releaseInventory(@PathVariable String productId, @RequestParam int quantity, @RequestParam String orderId) {
        InventoryItem item = inventoryMap.get(productId);
        if (item != null) {
            item.setQuantity(item.getQuantity() + quantity);
            inventoryMap.put(productId, item);
            
            // 记录交易
            recordTransaction(productId, "IN", quantity, "Release reserve for order " + orderId);
        }
        return item;
    }
    
    // 设置库存阈值
    @PutMapping("/{productId}/thresholds")
    public InventoryItem setThresholds(@PathVariable String productId, @RequestParam int minThreshold, @RequestParam int maxThreshold) {
        InventoryItem item = inventoryMap.get(productId);
        if (item != null) {
            item.setMinThreshold(minThreshold);
            item.setMaxThreshold(maxThreshold);
            inventoryMap.put(productId, item);
        }
        return item;
    }
    
    // 查询库存交易记录
    @GetMapping("/{productId}/transactions")
    public List<InventoryTransaction> getInventoryTransactions(@PathVariable String productId, 
                                                             @RequestParam(required = false) String type, 
                                                             @RequestParam(required = false) String startDate, 
                                                             @RequestParam(required = false) String endDate) {
        List<InventoryTransaction> transactions = transactionMap.getOrDefault(productId, new ArrayList<>());
        
        if (type != null) {
            transactions = transactions.stream().filter(t -> t.getType().equals(type)).collect(Collectors.toList());
        }
        
        // 简单的日期过滤（实际项目中应该使用更复杂的日期处理）
        if (startDate != null) {
            transactions = transactions.stream().filter(t -> t.getTimestamp().compareTo(startDate) >= 0).collect(Collectors.toList());
        }
        
        if (endDate != null) {
            transactions = transactions.stream().filter(t -> t.getTimestamp().compareTo(endDate) <= 0).collect(Collectors.toList());
        }
        
        return transactions;
    }
    
    // 库存预警
    @GetMapping("/alerts")
    public List<InventoryAlert> getInventoryAlerts() {
        List<InventoryAlert> alerts = new ArrayList<>();
        
        for (InventoryItem item : inventoryMap.values()) {
            if (item.getQuantity() <= item.getMinThreshold()) {
                alerts.add(new InventoryAlert(item.getProductId(), item.getName(), item.getQuantity(), item.getMinThreshold(), "LOW_STOCK"));
            } else if (item.getQuantity() > item.getMaxThreshold()) {
                alerts.add(new InventoryAlert(item.getProductId(), item.getName(), item.getQuantity(), item.getMaxThreshold(), "OVERSTOCK"));
            }
        }
        
        return alerts;
    }
    
    // 库存统计
    @GetMapping("/stats")
    public InventoryStats getInventoryStats() {
        int totalItems = inventoryMap.size();
        long totalStock = inventoryMap.values().stream()
                .mapToLong(InventoryItem::getQuantity)
                .sum();
        long lowStockItems = inventoryMap.values().stream()
                .filter(item -> item.getQuantity() <= item.getMinThreshold())
                .count();
        long overstockItems = inventoryMap.values().stream()
                .filter(item -> item.getQuantity() > item.getMaxThreshold())
                .count();
        
        return new InventoryStats(totalItems, totalStock, lowStockItems, overstockItems);
    }
    
    // 辅助方法：记录交易
    private void recordTransaction(String productId, String type, int quantity, String reason) {
        String transactionId = "TRX" + transactionIdGenerator.incrementAndGet();
        InventoryTransaction transaction = new InventoryTransaction(
            transactionId,
            productId,
            type,
            quantity,
            java.time.LocalDateTime.now().toString(),
            reason
        );
        
        List<InventoryTransaction> transactions = transactionMap.getOrDefault(productId, new ArrayList<>());
        transactions.add(transaction);
        transactionMap.put(productId, transactions);
    }
    
    // 内部类：库存项目模型
    static class InventoryItem {
        private String productId;
        private String name;
        private int quantity;
        private int maxThreshold;
        private int minThreshold;
        
        public InventoryItem() {}
        
        public InventoryItem(String productId, String name, int quantity, int maxThreshold, int minThreshold) {
            this.productId = productId;
            this.name = name;
            this.quantity = quantity;
            this.maxThreshold = maxThreshold;
            this.minThreshold = minThreshold;
        }
        
        // Getters and Setters
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public int getMaxThreshold() { return maxThreshold; }
        public void setMaxThreshold(int maxThreshold) { this.maxThreshold = maxThreshold; }
        public int getMinThreshold() { return minThreshold; }
        public void setMinThreshold(int minThreshold) { this.minThreshold = minThreshold; }
    }
    
    // 内部类：库存交易模型
    static class InventoryTransaction {
        private String transactionId;
        private String productId;
        private String type;
        private int quantity;
        private String timestamp;
        private String reason;
        
        public InventoryTransaction() {}
        
        public InventoryTransaction(String transactionId, String productId, String type, int quantity, String timestamp, String reason) {
            this.transactionId = transactionId;
            this.productId = productId;
            this.type = type;
            this.quantity = quantity;
            this.timestamp = timestamp;
            this.reason = reason;
        }
        
        // Getters and Setters
        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
    
    // 内部类：批量库存请求模型
    static class BatchInventoryRequest {
        private String productId;
        private int quantity;
        private String type;
        private String reason;
        
        // Getters and Setters
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
    
    // 内部类：库存预留模型
    static class InventoryReservation {
        private String productId;
        private String orderId;
        private int quantity;
        private String timestamp;
        
        public InventoryReservation() {}
        
        public InventoryReservation(String productId, String orderId, int quantity, String timestamp) {
            this.productId = productId;
            this.orderId = orderId;
            this.quantity = quantity;
            this.timestamp = timestamp;
        }
        
        // Getters and Setters
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }
    
    // 内部类：库存预警模型
    static class InventoryAlert {
        private String productId;
        private String productName;
        private int currentStock;
        private int threshold;
        private String alertType;
        
        public InventoryAlert() {}
        
        public InventoryAlert(String productId, String productName, int currentStock, int threshold, String alertType) {
            this.productId = productId;
            this.productName = productName;
            this.currentStock = currentStock;
            this.threshold = threshold;
            this.alertType = alertType;
        }
        
        // Getters and Setters
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public int getCurrentStock() { return currentStock; }
        public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }
        public int getThreshold() { return threshold; }
        public void setThreshold(int threshold) { this.threshold = threshold; }
        public String getAlertType() { return alertType; }
        public void setAlertType(String alertType) { this.alertType = alertType; }
    }
    
    // 内部类：库存统计模型
    static class InventoryStats {
        private int totalItems;
        private long totalStock;
        private long lowStockItems;
        private long overstockItems;
        
        public InventoryStats() {}
        
        public InventoryStats(int totalItems, long totalStock, long lowStockItems, long overstockItems) {
            this.totalItems = totalItems;
            this.totalStock = totalStock;
            this.lowStockItems = lowStockItems;
            this.overstockItems = overstockItems;
        }
        
        // Getters and Setters
        public int getTotalItems() { return totalItems; }
        public void setTotalItems(int totalItems) { this.totalItems = totalItems; }
        public long getTotalStock() { return totalStock; }
        public void setTotalStock(long totalStock) { this.totalStock = totalStock; }
        public long getLowStockItems() { return lowStockItems; }
        public void setLowStockItems(long lowStockItems) { this.lowStockItems = lowStockItems; }
        public long getOverstockItems() { return overstockItems; }
        public void setOverstockItems(long overstockItems) { this.overstockItems = overstockItems; }
    }
}