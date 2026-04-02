# Demo 演示应用

两个用于测试录制回放平台的 Spring Boot 演示应用。

## 应用说明

| 应用 | 端口 | 接口 |
|------|------|------|
| demo-order-service | 8081 | 订单 CRUD（查询/创建/更新状态/删除/统计） |
| demo-user-service  | 8082 | 用户 CRUD（查询/注册/更新/详情） |

## 构建与运行

### 前提：需要 JDK 8+ 和 Maven

```bash
# 检查环境
java -version
mvn -version
```

### 构建 demo-order-service

```bash
cd demo-order-service
mvn clean package -DskipTests
# 生成 target/demo-order-service.jar
```

### 构建 demo-user-service

```bash
cd demo-user-service
mvn clean package -DskipTests
# 生成 target/demo-user-service.jar
```

### 启动服务

```bash
# 终端1 - 订单服务（端口 8081）
java -jar demo-order-service/target/demo-order-service.jar

# 终端2 - 用户服务（端口 8082）
java -jar demo-user-service/target/demo-user-service.jar
```

启动成功后验证：
```bash
curl http://localhost:8081/api/orders
curl http://localhost:8082/api/users
```

---

## 注册到平台

### 第一步：修改配置

编辑 `register_apps.py`，修改 `CONFIG` 部分：

```python
CONFIG = {
    "ssh_host": "你的目标服务器IP",
    "ssh_user": "root",
    "ssh_key_path": "/home/test/.ssh/id_rsa",  # 平台所在机器的私钥路径
    # ...
}
```

### 第二步：运行注册脚本

```bash
# 确保平台后端已启动（http://localhost:8000）
python3 register_apps.py

# 如果后端在其他地址
python3 register_apps.py --api http://192.168.1.10:8000
```

---

## 发送测试请求（录制阶段使用）

在平台上挂载 Agent 并开启录制会话之后，运行此脚本产生可录制的真实流量：

```bash
bash test_requests.sh
```

脚本会发送 12 条请求（订单服务 6 条 + 用户服务 6 条）。

---

## 接口列表

### 订单服务（:8081）

```
GET  /api/orders                        查询订单列表（支持 ?userId=xxx）
GET  /api/orders/{orderId}              查询单个订单
POST /api/orders                        创建订单
PUT  /api/orders/{orderId}/status       更新订单状态
DELETE /api/orders/{orderId}            删除订单
GET  /api/orders/stats                  汇总统计
```

### 用户服务（:8082）

```
GET  /api/users                         查询用户列表（支持 ?status=&level= 过滤）
GET  /api/users/{id}                    查询单个用户
POST /api/users                         注册新用户
PUT  /api/users/{id}                    更新用户信息
GET  /api/users/{id}/profile            查询用户详情（含积分/订单数）
```

---

## 预置测试数据

两个服务启动后内存中已有如下数据（重启后恢复）：

**订单数据：**
| orderId | userId | productName | 状态 |
|---------|--------|-------------|------|
| 1001 | user-001 | LAPTOP | PAID |
| 1002 | user-002 | PHONE | PENDING |
| 1003 | user-001 | HEADPHONE | SHIPPED |

**用户数据：**
| id | userId | name | 状态 | 等级 |
|----|--------|------|------|------|
| 101 | user-001 | 张三 | ACTIVE | NORMAL |
| 102 | user-002 | 李四 | ACTIVE | VIP |
| 103 | user-003 | 王五 | INACTIVE | NORMAL |
