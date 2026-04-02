package com.demo.product;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final Map<String, Product> productMap = new ConcurrentHashMap<>();
    private final Map<String, List<ProductReview>> productReviews = new ConcurrentHashMap<>();
    
    @Autowired
    private RestTemplate restTemplate;
    
    // 初始化测试数据
    public ProductController() {
        // 初始化商品数据
        productMap.put("P001", new Product("P001", "Laptop Pro", "High performance laptop", 9999.99, 100, "ELECTRONICS"));
        productMap.put("P002", new Product("P002", "Smartphone X", "Latest smartphone", 5999.99, 200, "ELECTRONICS"));
        productMap.put("P003", new Product("P003", "Wireless Headphones", "Noise canceling headphones", 1999.99, 150, "ELECTRONICS"));
        productMap.put("P004", new Product("P004", "Smart Watch", "Fitness tracking watch", 1299.99, 300, "ELECTRONICS"));
        productMap.put("P005", new Product("P005", "Bluetooth Speaker", "Portable speaker", 599.99, 250, "ELECTRONICS"));
        
        // 初始化商品评论
        List<ProductReview> reviewsP001 = new ArrayList<>();
        reviewsP001.add(new ProductReview("R001", "P001", "user-001", 5, "Excellent laptop!", "2026-01-01"));
        reviewsP001.add(new ProductReview("R002", "P001", "user-002", 4, "Good performance", "2026-01-02"));
        productReviews.put("P001", reviewsP001);
        
        List<ProductReview> reviewsP002 = new ArrayList<>();
        reviewsP002.add(new ProductReview("R003", "P002", "user-003", 5, "Best smartphone ever", "2026-01-03"));
        productReviews.put("P002", reviewsP002);
    }
    
    // 查询商品列表
    @GetMapping
    public List<Product> getProducts(@RequestParam(required = false) String category, 
                                    @RequestParam(required = false) Double minPrice, 
                                    @RequestParam(required = false) Double maxPrice) {
        List<Product> result = new ArrayList<>(productMap.values());
        
        if (category != null) {
            result = result.stream().filter(p -> p.getCategory().equals(category)).collect(Collectors.toList());
        }
        
        if (minPrice != null) {
            result = result.stream().filter(p -> p.getPrice() >= minPrice).collect(Collectors.toList());
        }
        
        if (maxPrice != null) {
            result = result.stream().filter(p -> p.getPrice() <= maxPrice).collect(Collectors.toList());
        }
        
        return result;
    }
    
    // 查询单个商品
    @GetMapping("/{productId}")
    public Product getProduct(@PathVariable String productId) {
        return productMap.get(productId);
    }
    
    // 创建商品
    @PostMapping
    public Product createProduct(@RequestBody Product product) {
        productMap.put(product.getProductId(), product);
        return product;
    }
    
    // 更新商品
    @PutMapping("/{productId}")
    public Product updateProduct(@PathVariable String productId, @RequestBody Product product) {
        product.setProductId(productId);
        productMap.put(productId, product);
        return product;
    }
    
    // 删除商品
    @DeleteMapping("/{productId}")
    public String deleteProduct(@PathVariable String productId) {
        productMap.remove(productId);
        productReviews.remove(productId);
        return "Product deleted successfully";
    }
    
    // 商品库存管理
    @PutMapping("/{productId}/stock")
    public Product updateStock(@PathVariable String productId, @RequestParam int quantity) {
        Product product = productMap.get(productId);
        if (product != null) {
            product.setStock(product.getStock() + quantity);
            productMap.put(productId, product);
        }
        return product;
    }
    
    // 获取商品评论
    @GetMapping("/{productId}/reviews")
    public List<ProductReview> getProductReviews(@PathVariable String productId) {
        return productReviews.getOrDefault(productId, new ArrayList<>());
    }
    
    // 添加商品评论
    @PostMapping("/{productId}/reviews")
    public ProductReview addProductReview(@PathVariable String productId, @RequestBody ProductReview review) {
        review.setProductId(productId);
        List<ProductReview> reviews = productReviews.getOrDefault(productId, new ArrayList<>());
        reviews.add(review);
        productReviews.put(productId, reviews);
        return review;
    }
    
    // 商品搜索
    @GetMapping("/search")
    public List<Product> searchProducts(@RequestParam String keyword) {
        return productMap.values().stream()
                .filter(p -> p.getName().contains(keyword) || p.getDescription().contains(keyword))
                .collect(Collectors.toList());
    }
    
    // 商品推荐（基于类别）
    @GetMapping("/recommendations/{productId}")
    public List<Product> getRecommendations(@PathVariable String productId) {
        Product product = productMap.get(productId);
        if (product == null) {
            return new ArrayList<>();
        }
        
        String category = product.getCategory();
        return productMap.values().stream()
                .filter(p -> p.getCategory().equals(category) && !p.getProductId().equals(productId))
                .limit(3)
                .collect(Collectors.toList());
    }
    
    // 商品统计
    @GetMapping("/stats")
    public ProductStats getProductStats() {
        int totalProducts = productMap.size();
        double totalValue = productMap.values().stream()
                .mapToDouble(p -> p.getPrice() * p.getStock())
                .sum();
        long totalStock = productMap.values().stream()
                .mapToLong(Product::getStock)
                .sum();
        
        return new ProductStats(totalProducts, totalValue, totalStock);
    }
    
    // 内部类：商品模型
    static class Product {
        private String productId;
        private String name;
        private String description;
        private double price;
        private int stock;
        private String category;
        
        public Product() {}
        
        public Product(String productId, String name, String description, double price, int stock, String category) {
            this.productId = productId;
            this.name = name;
            this.description = description;
            this.price = price;
            this.stock = stock;
            this.category = category;
        }
        
        // Getters and Setters
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        public int getStock() { return stock; }
        public void setStock(int stock) { this.stock = stock; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
    }
    
    // 内部类：商品评论模型
    static class ProductReview {
        private String reviewId;
        private String productId;
        private String userId;
        private int rating;
        private String comment;
        private String date;
        
        public ProductReview() {}
        
        public ProductReview(String reviewId, String productId, String userId, int rating, String comment, String date) {
            this.reviewId = reviewId;
            this.productId = productId;
            this.userId = userId;
            this.rating = rating;
            this.comment = comment;
            this.date = date;
        }
        
        // Getters and Setters
        public String getReviewId() { return reviewId; }
        public void setReviewId(String reviewId) { this.reviewId = reviewId; }
        public String getProductId() { return productId; }
        public void setProductId(String productId) { this.productId = productId; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
    }
    
    // 内部类：商品统计模型
    static class ProductStats {
        private int totalProducts;
        private double totalValue;
        private long totalStock;
        
        public ProductStats() {}
        
        public ProductStats(int totalProducts, double totalValue, long totalStock) {
            this.totalProducts = totalProducts;
            this.totalValue = totalValue;
            this.totalStock = totalStock;
        }
        
        // Getters and Setters
        public int getTotalProducts() { return totalProducts; }
        public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }
        public double getTotalValue() { return totalValue; }
        public void setTotalValue(double totalValue) { this.totalValue = totalValue; }
        public long getTotalStock() { return totalStock; }
        public void setTotalStock(long totalStock) { this.totalStock = totalStock; }
    }
}