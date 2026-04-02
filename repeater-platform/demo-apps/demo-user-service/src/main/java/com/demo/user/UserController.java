package com.demo.user;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final Map<Long, Map<String, Object>> store = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(100);

    // 预置一些测试数据
    public UserController() {
        addSample(101L, "user-001", "张三", "zhangsan@example.com", "13800001111", "ACTIVE", "NORMAL");
        addSample(102L, "user-002", "李四", "lisi@example.com", "13800002222", "ACTIVE", "VIP");
        addSample(103L, "user-003", "王五", "wangwu@example.com", "13800003333", "INACTIVE", "NORMAL");
    }

    private void addSample(Long id, String userId, String name, String email, String phone, String status, String level) {
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", id);
        user.put("userId", userId);
        user.put("name", name);
        user.put("email", email);
        user.put("phone", phone);
        user.put("status", status);
        user.put("level", level);
        user.put("createdAt", "2026-01-01T08:00:00");
        store.put(id, user);
    }

    /**
     * GET /api/users  - 查询用户列表
     * 支持 ?status=ACTIVE&level=VIP 过滤
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> listUsers(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String level,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {

        List<Map<String, Object>> users = new ArrayList<>(store.values());
        if (status != null && !status.isEmpty()) {
            users.removeIf(u -> !status.equals(u.get("status")));
        }
        if (level != null && !level.isEmpty()) {
            users.removeIf(u -> !level.equals(u.get("level")));
        }
        int total = users.size();
        int from = (page - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        List<Map<String, Object>> paged = from < total ? users.subList(from, to) : Collections.emptyList();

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
     * GET /api/users/{id}  - 查询单个用户
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getUser(@PathVariable Long id) {
        Map<String, Object> user = store.get(id);
        if (user == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 404);
            err.put("message", "User not found: " + id);
            return ResponseEntity.status(404).body(err);
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "success");
        resp.put("data", user);
        return ResponseEntity.ok(resp);
    }

    /**
     * POST /api/users  - 注册新用户
     * Body: { "name": "xxx", "email": "xxx", "phone": "xxx" }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createUser(@RequestBody Map<String, Object> body) {
        long newId = idGen.incrementAndGet();
        String userId = "user-" + String.format("%03d", newId);
        String name = (String) body.getOrDefault("name", "新用户");
        String email = (String) body.getOrDefault("email", "");
        String phone = (String) body.getOrDefault("phone", "");

        // 简单校验
        if (email.isEmpty()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 400);
            err.put("message", "email is required");
            return ResponseEntity.status(400).body(err);
        }

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", newId);
        user.put("userId", userId);
        user.put("name", name);
        user.put("email", email);
        user.put("phone", phone);
        user.put("status", "ACTIVE");
        user.put("level", "NORMAL");
        user.put("createdAt", LocalDateTime.now().toString());
        store.put(newId, user);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "User registered");
        resp.put("data", user);
        return ResponseEntity.status(201).body(resp);
    }

    /**
     * PUT /api/users/{id}  - 更新用户信息
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateUser(
            @PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> user = store.get(id);
        if (user == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 404);
            err.put("message", "User not found: " + id);
            return ResponseEntity.status(404).body(err);
        }
        // 只更新传入的字段
        if (body.containsKey("name")) user.put("name", body.get("name"));
        if (body.containsKey("phone")) user.put("phone", body.get("phone"));
        if (body.containsKey("level")) user.put("level", body.get("level"));
        if (body.containsKey("status")) user.put("status", body.get("status"));
        user.put("updatedAt", LocalDateTime.now().toString());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "User updated");
        resp.put("data", user);
        return ResponseEntity.ok(resp);
    }

    /**
     * GET /api/users/{id}/profile  - 获取用户详情（含积分等扩展信息）
     */
    @GetMapping("/{id}/profile")
    public ResponseEntity<Map<String, Object>> getUserProfile(@PathVariable Long id) {
        Map<String, Object> user = store.get(id);
        if (user == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("code", 404);
            err.put("message", "User not found: " + id);
            return ResponseEntity.status(404).body(err);
        }
        Map<String, Object> profile = new LinkedHashMap<>(user);
        // 扩展字段（模拟从其他服务获取）
        profile.put("points", (id % 3 == 0) ? 0 : (id * 150));
        profile.put("orderCount", (id % 2 == 0) ? 5 : 3);
        profile.put("lastLoginAt", "2026-03-21T09:30:00");

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", 0);
        resp.put("message", "success");
        resp.put("data", profile);
        return ResponseEntity.ok(resp);
    }
}
