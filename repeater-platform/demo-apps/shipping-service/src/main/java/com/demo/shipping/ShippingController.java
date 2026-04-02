package com.demo.shipping;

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
@RequestMapping("/api/shipping")
public class ShippingController {
    private final Map<String, Shipment> shipmentMap = new ConcurrentHashMap<>();
    private final Map<String, List<ShipmentTracking>> trackingMap = new ConcurrentHashMap<>();
    private final AtomicLong shipmentIdGenerator = new AtomicLong(4000);
    private final AtomicLong trackingIdGenerator = new AtomicLong(5000);
    
    @Autowired
    private RestTemplate restTemplate;
    
    // 初始化测试数据
    public ShippingController() {
        // 初始化物流订单
        shipmentMap.put("SHIP4001", new Shipment("SHIP4001", "order-1001", "user-001", "张三", "13800138001", "北京市朝阳区", "上海市浦东新区", "STANDARD", 10.0, "DELIVERED", "2026-01-01 10:00:00", "2026-01-03 14:30:00"));
        shipmentMap.put("SHIP4002", new Shipment("SHIP4002", "order-1002", "user-002", "李四", "13900139002", "北京市海淀区", "广州市天河区", "EXPRESS", 20.0, "IN_TRANSIT", "2026-01-02 09:00:00", null));
        shipmentMap.put("SHIP4003", new Shipment("SHIP4003", "order-1003", "user-001", "张三", "13800138001", "北京市朝阳区", "深圳市南山区", "STANDARD", 15.0, "PENDING", "2026-01-03 11:00:00", null));
        
        // 初始化物流跟踪记录
        List<ShipmentTracking> tracking4001 = new ArrayList<>();
        tracking4001.add(new ShipmentTracking("TRK5001", "SHIP4001", "订单创建", "2026-01-01 10:00:00", "系统"));
        tracking4001.add(new ShipmentTracking("TRK5002", "SHIP4001", "包裹已揽收", "2026-01-01 14:30:00", "北京朝阳营业部"));
        tracking4001.add(new ShipmentTracking("TRK5003", "SHIP4001", "运输中", "2026-01-02 08:00:00", "北京转运中心"));
        tracking4001.add(new ShipmentTracking("TRK5004", "SHIP4001", "运输中", "2026-01-02 20:00:00", "上海转运中心"));
        tracking4001.add(new ShipmentTracking("TRK5005", "SHIP4001", "派送中", "2026-01-03 09:00:00", "上海浦东营业部"));
        tracking4001.add(new ShipmentTracking("TRK5006", "SHIP4001", "已签收", "2026-01-03 14:30:00", "上海浦东营业部"));
        trackingMap.put("SHIP4001", tracking4001);
        
        List<ShipmentTracking> tracking4002 = new ArrayList<>();
        tracking4002.add(new ShipmentTracking("TRK5007", "SHIP4002", "订单创建", "2026-01-02 09:00:00", "系统"));
        tracking4002.add(new ShipmentTracking("TRK5008", "SHIP4002", "包裹已揽收", "2026-01-02 12:00:00", "北京海淀营业部"));
        tracking4002.add(new ShipmentTracking("TRK5009", "SHIP4002", "运输中", "2026-01-02 18:00:00", "北京转运中心"));
        tracking4002.add(new ShipmentTracking("TRK5010", "SHIP4002", "运输中", "2026-01-03 06:00:00", "广州转运中心"));
        trackingMap.put("SHIP4002", tracking4002);
        
        List<ShipmentTracking> tracking4003 = new ArrayList<>();
        tracking4003.add(new ShipmentTracking("TRK5011", "SHIP4003", "订单创建", "2026-01-03 11:00:00", "系统"));
        trackingMap.put("SHIP4003", tracking4003);
    }
    
    // 创建物流订单
    @PostMapping
    public Shipment createShipment(@RequestBody ShipmentRequest request) {
        String shipmentId = "SHIP" + shipmentIdGenerator.incrementAndGet();
        Shipment shipment = new Shipment(
            shipmentId,
            request.getOrderId(),
            request.getUserId(),
            request.getRecipientName(),
            request.getRecipientPhone(),
            request.getSenderAddress(),
            request.getRecipientAddress(),
            request.getShippingMethod(),
            request.getShippingFee(),
            "PENDING",
            java.time.LocalDateTime.now().toString(),
            null
        );
        shipmentMap.put(shipmentId, shipment);
        
        // 记录初始跟踪
        recordTracking(shipmentId, "订单创建", "系统");
        
        return shipment;
    }
    
    // 查询物流订单列表
    @GetMapping
    public List<Shipment> getShipments(@RequestParam(required = false) String orderId, 
                                      @RequestParam(required = false) String userId, 
                                      @RequestParam(required = false) String status) {
        List<Shipment> result = new ArrayList<>(shipmentMap.values());
        
        if (orderId != null) {
            result = result.stream().filter(s -> s.getOrderId().equals(orderId)).collect(Collectors.toList());
        }
        
        if (userId != null) {
            result = result.stream().filter(s -> s.getUserId().equals(userId)).collect(Collectors.toList());
        }
        
        if (status != null) {
            result = result.stream().filter(s -> s.getStatus().equals(status)).collect(Collectors.toList());
        }
        
        return result;
    }
    
    // 查询单个物流订单
    @GetMapping("/{shipmentId}")
    public Shipment getShipment(@PathVariable String shipmentId) {
        return shipmentMap.get(shipmentId);
    }
    
    // 更新物流状态
    @PutMapping("/{shipmentId}/status")
    public Shipment updateShipmentStatus(@PathVariable String shipmentId, @RequestParam String status, @RequestParam(required = false) String location) {
        Shipment shipment = shipmentMap.get(shipmentId);
        if (shipment != null) {
            shipment.setStatus(status);
            
            // 如果状态为已送达，更新送达时间
            if (status.equals("DELIVERED")) {
                shipment.setDeliveredTime(java.time.LocalDateTime.now().toString());
            }
            
            shipmentMap.put(shipmentId, shipment);
            
            // 记录跟踪
            String description = getStatusDescription(status);
            recordTracking(shipmentId, description, location != null ? location : "系统");
        }
        return shipment;
    }
    
    // 获取物流跟踪
    @GetMapping("/{shipmentId}/tracking")
    public List<ShipmentTracking> getShipmentTracking(@PathVariable String shipmentId) {
        return trackingMap.getOrDefault(shipmentId, new ArrayList<>());
    }
    
    // 批量更新物流状态
    @PostMapping("/batch/status")
    public List<Shipment> batchUpdateStatus(@RequestBody List<BatchStatusUpdate> updates) {
        List<Shipment> updatedShipments = new ArrayList<>();
        
        for (BatchStatusUpdate update : updates) {
            Shipment shipment = updateShipmentStatus(update.getShipmentId(), update.getStatus(), update.getLocation());
            if (shipment != null) {
                updatedShipments.add(shipment);
            }
        }
        
        return updatedShipments;
    }
    
    // 取消物流订单
    @PostMapping("/{shipmentId}/cancel")
    public Shipment cancelShipment(@PathVariable String shipmentId, @RequestParam String reason) {
        Shipment shipment = shipmentMap.get(shipmentId);
        if (shipment != null && !shipment.getStatus().equals("DELIVERED")) {
            shipment.setStatus("CANCELLED");
            shipmentMap.put(shipmentId, shipment);
            
            // 记录跟踪
            recordTracking(shipmentId, "订单取消: " + reason, "系统");
        }
        return shipment;
    }
    
    // 估算运费
    @PostMapping("/estimate")
    public ShippingEstimate estimateShipping(@RequestBody ShippingEstimateRequest request) {
        // 简单的运费估算逻辑
        double baseFee = 10.0;
        double weightFee = request.getWeight() * 2.0;
        double distanceFee = request.getDistance() * 0.5;
        
        double totalFee = baseFee + weightFee + distanceFee;
        
        // 根据配送方式调整
        if (request.getShippingMethod().equals("EXPRESS")) {
            totalFee *= 1.5;
        } else if (request.getShippingMethod().equals("SAME_DAY")) {
            totalFee *= 2.0;
        }
        
        // 计算预计送达时间
        String estimatedDeliveryTime;
        if (request.getShippingMethod().equals("SAME_DAY")) {
            estimatedDeliveryTime = java.time.LocalDateTime.now().plusDays(1).toString();
        } else if (request.getShippingMethod().equals("EXPRESS")) {
            estimatedDeliveryTime = java.time.LocalDateTime.now().plusDays(2).toString();
        } else {
            estimatedDeliveryTime = java.time.LocalDateTime.now().plusDays(3).toString();
        }
        
        return new ShippingEstimate(totalFee, estimatedDeliveryTime);
    }
    
    // 物流统计
    @GetMapping("/stats")
    public ShippingStats getShippingStats() {
        int totalShipments = shipmentMap.size();
        long deliveredShipments = shipmentMap.values().stream()
                .filter(s -> s.getStatus().equals("DELIVERED"))
                .count();
        long inTransitShipments = shipmentMap.values().stream()
                .filter(s -> s.getStatus().equals("IN_TRANSIT"))
                .count();
        long pendingShipments = shipmentMap.values().stream()
                .filter(s -> s.getStatus().equals("PENDING"))
                .count();
        long cancelledShipments = shipmentMap.values().stream()
                .filter(s -> s.getStatus().equals("CANCELLED"))
                .count();
        
        double totalRevenue = shipmentMap.values().stream()
                .mapToDouble(Shipment::getShippingFee)
                .sum();
        
        return new ShippingStats(totalShipments, deliveredShipments, inTransitShipments, pendingShipments, cancelledShipments, totalRevenue);
    }
    
    // 辅助方法：记录跟踪
    private void recordTracking(String shipmentId, String description, String location) {
        String trackingId = "TRK" + trackingIdGenerator.incrementAndGet();
        ShipmentTracking tracking = new ShipmentTracking(
            trackingId,
            shipmentId,
            description,
            java.time.LocalDateTime.now().toString(),
            location
        );
        
        List<ShipmentTracking> trackings = trackingMap.getOrDefault(shipmentId, new ArrayList<>());
        trackings.add(tracking);
        trackingMap.put(shipmentId, trackings);
    }
    
    // 辅助方法：获取状态描述
    private String getStatusDescription(String status) {
        switch (status) {
            case "PENDING": return "等待揽收";
            case "IN_TRANSIT": return "运输中";
            case "DELIVERED": return "已签收";
            case "CANCELLED": return "订单取消";
            default: return status;
        }
    }
    
    // 内部类：物流订单模型
    static class Shipment {
        private String shipmentId;
        private String orderId;
        private String userId;
        private String recipientName;
        private String recipientPhone;
        private String senderAddress;
        private String recipientAddress;
        private String shippingMethod;
        private double shippingFee;
        private String status;
        private String createTime;
        private String deliveredTime;
        
        public Shipment() {}
        
        public Shipment(String shipmentId, String orderId, String userId, String recipientName, String recipientPhone, 
                      String senderAddress, String recipientAddress, String shippingMethod, double shippingFee, 
                      String status, String createTime, String deliveredTime) {
            this.shipmentId = shipmentId;
            this.orderId = orderId;
            this.userId = userId;
            this.recipientName = recipientName;
            this.recipientPhone = recipientPhone;
            this.senderAddress = senderAddress;
            this.recipientAddress = recipientAddress;
            this.shippingMethod = shippingMethod;
            this.shippingFee = shippingFee;
            this.status = status;
            this.createTime = createTime;
            this.deliveredTime = deliveredTime;
        }
        
        // Getters and Setters
        public String getShipmentId() { return shipmentId; }
        public void setShipmentId(String shipmentId) { this.shipmentId = shipmentId; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getRecipientName() { return recipientName; }
        public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
        public String getRecipientPhone() { return recipientPhone; }
        public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
        public String getSenderAddress() { return senderAddress; }
        public void setSenderAddress(String senderAddress) { this.senderAddress = senderAddress; }
        public String getRecipientAddress() { return recipientAddress; }
        public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }
        public String getShippingMethod() { return shippingMethod; }
        public void setShippingMethod(String shippingMethod) { this.shippingMethod = shippingMethod; }
        public double getShippingFee() { return shippingFee; }
        public void setShippingFee(double shippingFee) { this.shippingFee = shippingFee; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getCreateTime() { return createTime; }
        public void setCreateTime(String createTime) { this.createTime = createTime; }
        public String getDeliveredTime() { return deliveredTime; }
        public void setDeliveredTime(String deliveredTime) { this.deliveredTime = deliveredTime; }
    }
    
    // 内部类：物流跟踪模型
    static class ShipmentTracking {
        private String trackingId;
        private String shipmentId;
        private String description;
        private String timestamp;
        private String location;
        
        public ShipmentTracking() {}
        
        public ShipmentTracking(String trackingId, String shipmentId, String description, String timestamp, String location) {
            this.trackingId = trackingId;
            this.shipmentId = shipmentId;
            this.description = description;
            this.timestamp = timestamp;
            this.location = location;
        }
        
        // Getters and Setters
        public String getTrackingId() { return trackingId; }
        public void setTrackingId(String trackingId) { this.trackingId = trackingId; }
        public String getShipmentId() { return shipmentId; }
        public void setShipmentId(String shipmentId) { this.shipmentId = shipmentId; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
    }
    
    // 内部类：物流订单请求模型
    static class ShipmentRequest {
        private String orderId;
        private String userId;
        private String recipientName;
        private String recipientPhone;
        private String senderAddress;
        private String recipientAddress;
        private String shippingMethod;
        private double shippingFee;
        
        // Getters and Setters
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getRecipientName() { return recipientName; }
        public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
        public String getRecipientPhone() { return recipientPhone; }
        public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
        public String getSenderAddress() { return senderAddress; }
        public void setSenderAddress(String senderAddress) { this.senderAddress = senderAddress; }
        public String getRecipientAddress() { return recipientAddress; }
        public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }
        public String getShippingMethod() { return shippingMethod; }
        public void setShippingMethod(String shippingMethod) { this.shippingMethod = shippingMethod; }
        public double getShippingFee() { return shippingFee; }
        public void setShippingFee(double shippingFee) { this.shippingFee = shippingFee; }
    }
    
    // 内部类：批量状态更新模型
    static class BatchStatusUpdate {
        private String shipmentId;
        private String status;
        private String location;
        
        // Getters and Setters
        public String getShipmentId() { return shipmentId; }
        public void setShipmentId(String shipmentId) { this.shipmentId = shipmentId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
    }
    
    // 内部类：运费估算请求模型
    static class ShippingEstimateRequest {
        private double weight;
        private double distance;
        private String shippingMethod;
        
        // Getters and Setters
        public double getWeight() { return weight; }
        public void setWeight(double weight) { this.weight = weight; }
        public double getDistance() { return distance; }
        public void setDistance(double distance) { this.distance = distance; }
        public String getShippingMethod() { return shippingMethod; }
        public void setShippingMethod(String shippingMethod) { this.shippingMethod = shippingMethod; }
    }
    
    // 内部类：运费估算响应模型
    static class ShippingEstimate {
        private double estimatedFee;
        private String estimatedDeliveryTime;
        
        public ShippingEstimate() {}
        
        public ShippingEstimate(double estimatedFee, String estimatedDeliveryTime) {
            this.estimatedFee = estimatedFee;
            this.estimatedDeliveryTime = estimatedDeliveryTime;
        }
        
        // Getters and Setters
        public double getEstimatedFee() { return estimatedFee; }
        public void setEstimatedFee(double estimatedFee) { this.estimatedFee = estimatedFee; }
        public String getEstimatedDeliveryTime() { return estimatedDeliveryTime; }
        public void setEstimatedDeliveryTime(String estimatedDeliveryTime) { this.estimatedDeliveryTime = estimatedDeliveryTime; }
    }
    
    // 内部类：物流统计模型
    static class ShippingStats {
        private int totalShipments;
        private long deliveredShipments;
        private long inTransitShipments;
        private long pendingShipments;
        private long cancelledShipments;
        private double totalRevenue;
        
        public ShippingStats() {}
        
        public ShippingStats(int totalShipments, long deliveredShipments, long inTransitShipments, 
                           long pendingShipments, long cancelledShipments, double totalRevenue) {
            this.totalShipments = totalShipments;
            this.deliveredShipments = deliveredShipments;
            this.inTransitShipments = inTransitShipments;
            this.pendingShipments = pendingShipments;
            this.cancelledShipments = cancelledShipments;
            this.totalRevenue = totalRevenue;
        }
        
        // Getters and Setters
        public int getTotalShipments() { return totalShipments; }
        public void setTotalShipments(int totalShipments) { this.totalShipments = totalShipments; }
        public long getDeliveredShipments() { return deliveredShipments; }
        public void setDeliveredShipments(long deliveredShipments) { this.deliveredShipments = deliveredShipments; }
        public long getInTransitShipments() { return inTransitShipments; }
        public void setInTransitShipments(long inTransitShipments) { this.inTransitShipments = inTransitShipments; }
        public long getPendingShipments() { return pendingShipments; }
        public void setPendingShipments(long pendingShipments) { this.pendingShipments = pendingShipments; }
        public long getCancelledShipments() { return cancelledShipments; }
        public void setCancelledShipments(long cancelledShipments) { this.cancelledShipments = cancelledShipments; }
        public double getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }
    }
}