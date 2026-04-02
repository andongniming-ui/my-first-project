# N-LSFT 贷款服务平台 API 接口文档

## 系统信息

| 环境 | 服务名 | 地址 | 说明 |
|------|--------|------|------|
| 测试基准环境（PL2） | n-lsft-pl2 | `http://localhost:8081` | 逻辑正确的基准版本，用于流量录制 |
| 回归验证环境（VT）  | n-lsft-vt  | `http://localhost:8082` | 含 10 个隐藏 Bug 的回归版本，用于流量回放对比 |

> **通用说明**
> - 所有请求/响应均为 `Content-Type: application/json`
> - 时间格式：`yyyy-MM-dd'T'HH:mm:ss.SSSSSS`（LocalDateTime）或 `yyyy-MM-dd`（LocalDate）
> - 金额字段单位：人民币元，精度保留 2 位小数
> - 利率字段为小数形式（如 `0.0688` = 年化利率 6.88%）

---

## 启动与测试

```bash
# 启动两套服务
bash /home/test/repeater-platform/demo-apps/start-lsft.sh

# 运行 10 个 Bug 检测测试（全通过则说明两套系统差异符合预期）
bash /home/test/repeater-platform/demo-apps/test-lsft.sh
```

---

## 公共枚举值

| 枚举类型 | 可选值 |
|----------|--------|
| CustomerStatus | `ACTIVE` `BLACKLISTED` `FROZEN` |
| EmploymentType | `EMPLOYED` `SELF_EMPLOYED` `FREELANCE` `UNEMPLOYED` |
| ProductType | `CONSUMER` `MORTGAGE` `BUSINESS` `AUTO` `EMERGENCY` |
| ProductStatus | `ACTIVE` `INACTIVE` |
| ApplicationStatus | `DRAFT` `SUBMITTED` `UNDER_REVIEW` `APPROVED` `REJECTED` `DISBURSED` `CANCELLED` |
| AccountStatus | `ACTIVE` `OVERDUE` `CLOSED` `WRITTEN_OFF` |
| ScheduleStatus | `PENDING` `PAID` `OVERDUE` `PARTIAL` |
| RepaymentStatus | `ON_TIME` `LATE` `PARTIAL` |
| RiskGrade | `A`（优质）`B`（良好）`C`（一般）`D`（较差）`E`（高风险） |

---

## Module 1：客户管理 `/api/customers`

### 1.1 获取客户分页列表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers` |
| 说明 | 返回客户分页列表，支持按状态过滤，默认按创建时间降序 |

**Query 参数**

| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| page | int | 否 | 0 | 页码，从 0 开始 |
| size | int | 否 | 10 | 每页条数 |
| status | string | 否 | - | 按状态过滤，枚举值：`ACTIVE` `BLACKLISTED` `FROZEN` |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| content | array | 当前页的客户对象列表 |
| totalElements | long | **总记录数**（注意：VT Bug3 此处返回当前页实际条数） |
| totalPages | int | 总页数 |
| page | int | 当前页码 |
| size | int | 每页大小 |

**示例**

```bash
curl "http://localhost:8081/api/customers?page=0&size=3"
```

```json
{
    "content": [
        {
            "id": 15,
            "name": "Pan Yu",
            "phone": "13800000015",
            "email": "panyu@example.com",
            "idCard": null,
            "address": null,
            "creditScore": 800,
            "monthlyIncome": 28000.0,
            "existingMonthlyDebt": 3000.0,
            "status": "ACTIVE",
            "employmentType": "EMPLOYED",
            "riskGrade": "A",
            "createdAt": "2026-04-02T02:25:18.821923",
            "updatedAt": "2026-04-02T02:25:18.821925"
        }
    ],
    "totalElements": 15,
    "totalPages": 5,
    "page": 0,
    "size": 3
}
```

---

### 1.2 新建客户

| 属性 | 值 |
|------|-----|
| 方法 | `POST` |
| 路径 | `/api/customers` |
| 说明 | 创建新客户记录 |

**请求体字段**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 客户姓名 |
| phone | string | 是 | 手机号，系统内唯一 |
| email | string | 否 | 邮箱地址 |
| idCard | string | 否 | 身份证号 |
| address | string | 否 | 联系地址 |
| creditScore | int | 是 | 信用分，范围 300–950 |
| monthlyIncome | decimal | 是 | 月收入（元） |
| existingMonthlyDebt | decimal | 否 | 现有月度债务还款金额（元） |
| status | string | 否 | 客户状态，默认 `ACTIVE` |
| employmentType | string | 是 | 就业类型 |
| riskGrade | string | 否 | 风险等级 A–E |

**示例**

```bash
curl -X POST http://localhost:8081/api/customers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test User",
    "phone": "13900000099",
    "email": "test@example.com",
    "creditScore": 720,
    "monthlyIncome": 15000,
    "existingMonthlyDebt": 2000,
    "status": "ACTIVE",
    "employmentType": "EMPLOYED",
    "riskGrade": "B"
  }'
```

```json
{
    "id": 16,
    "name": "Test User",
    "phone": "13900000099",
    "email": "test@example.com",
    "creditScore": 720,
    "monthlyIncome": 15000.0,
    "existingMonthlyDebt": 2000.0,
    "status": "ACTIVE",
    "employmentType": "EMPLOYED",
    "riskGrade": "B",
    "createdAt": "2026-04-02T10:00:00.000000",
    "updatedAt": "2026-04-02T10:00:00.000000"
}
```

---

### 1.3 获取客户详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/{id}` |
| 说明 | 根据客户 ID 返回完整客户信息 |

**Path 参数**

| 参数名 | 类型 | 说明 |
|--------|------|------|
| id | long | 客户 ID |

**示例**

```bash
curl http://localhost:8081/api/customers/1
```

```json
{
    "id": 1,
    "name": "Zhang Wei",
    "phone": "13800000001",
    "email": "zhangwei@example.com",
    "idCard": null,
    "address": null,
    "creditScore": 850,
    "monthlyIncome": 25000.0,
    "existingMonthlyDebt": 2000.0,
    "status": "ACTIVE",
    "employmentType": "EMPLOYED",
    "riskGrade": "A",
    "createdAt": "2026-04-02T02:25:18.752431",
    "updatedAt": "2026-04-02T02:25:18.752437"
}
```

---

### 1.4 更新客户信息

| 属性 | 值 |
|------|-----|
| 方法 | `PUT` |
| 路径 | `/api/customers/{id}` |
| 说明 | 全量更新指定客户的信息 |

**Path 参数**

| 参数名 | 类型 | 说明 |
|--------|------|------|
| id | long | 客户 ID |

**请求体**：同新建客户，包含所有需更新的字段。

**示例**

```bash
curl -X PUT http://localhost:8081/api/customers/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Zhang Wei",
    "phone": "13800000001",
    "email": "zhangwei_new@example.com",
    "creditScore": 860,
    "monthlyIncome": 26000,
    "existingMonthlyDebt": 2000,
    "status": "ACTIVE",
    "employmentType": "EMPLOYED",
    "riskGrade": "A"
  }'
```

```json
{
    "id": 1,
    "name": "Zhang Wei",
    "email": "zhangwei_new@example.com",
    "creditScore": 860,
    "monthlyIncome": 26000.0,
    "status": "ACTIVE",
    "updatedAt": "2026-04-02T10:05:00.000000"
}
```

---

### 1.5 获取客户财务摘要

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/{id}/summary` |
| 说明 | 返回客户的信用评分、活跃贷款数量、未还款总额等财务概览 |

**Path 参数**

| 参数名 | 类型 | 说明 |
|--------|------|------|
| id | long | 客户 ID |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| customerId | long | 客户 ID |
| name | string | 客户姓名 |
| creditScore | int | 信用分 |
| riskGrade | string | 风险等级 |
| activeLoansCount | long | 当前 ACTIVE 状态贷款账户数量 |
| totalOutstandingBalance | decimal | ACTIVE + OVERDUE 账户的未还本金合计（元） |
| monthlyIncome | decimal | 月收入 |
| status | string | 客户状态 |

**示例**

```bash
curl http://localhost:8081/api/customers/1/summary
```

```json
{
    "customerId": 1,
    "name": "Zhang Wei",
    "creditScore": 850,
    "riskGrade": "A",
    "activeLoansCount": 1,
    "totalOutstandingBalance": 70000.0,
    "monthlyIncome": 25000.0,
    "status": "ACTIVE"
}
```

---

### 1.6 搜索客户

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/search` |
| 说明 | 按姓名（模糊匹配，不区分大小写）或手机号（模糊匹配）搜索客户 |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| q | string | 是 | 搜索关键词，同时匹配姓名和手机号 |

**示例**

```bash
curl "http://localhost:8081/api/customers/search?q=Zhang"
```

```json
[
    {
        "id": 1,
        "name": "Zhang Wei",
        "phone": "13800000001",
        "email": "zhangwei@example.com",
        "creditScore": 850,
        "monthlyIncome": 25000.0,
        "status": "ACTIVE",
        "employmentType": "EMPLOYED",
        "riskGrade": "A"
    }
]
```

---

### 1.7 客户汇总统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/stats` |
| 说明 | 返回全量客户统计数据 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| totalCustomers | long | 客户总数 |
| activeCount | long | ACTIVE 状态客户数 |
| blacklistedCount | long | BLACKLISTED 状态客户数 |
| frozenCount | long | FROZEN 状态客户数 |
| avgCreditScore | double | 所有客户平均信用分 |
| avgMonthlyIncome | double | 所有客户平均月收入（元） |

**示例**

```bash
curl http://localhost:8081/api/customers/stats
```

```json
{
    "totalCustomers": 15,
    "activeCount": 13,
    "blacklistedCount": 1,
    "frozenCount": 1,
    "avgCreditScore": 641.33,
    "avgMonthlyIncome": 15400.0
}
```

---

## Module 2：贷款产品 `/api/products`

### 2.1 获取产品列表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/products` |
| 说明 | 返回所有贷款产品，支持按类型和状态过滤（不分页，返回完整列表） |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| type | string | 否 | 产品类型：`CONSUMER` `MORTGAGE` `BUSINESS` `AUTO` `EMERGENCY` |
| status | string | 否 | 产品状态：`ACTIVE` `INACTIVE` |

**示例**

```bash
curl "http://localhost:8081/api/products?type=CONSUMER&status=ACTIVE"
```

```json
[
    {
        "id": 1,
        "name": "Personal Consumer Loan",
        "type": "CONSUMER",
        "annualInterestRate": 0.0688,
        "minAmount": 5000.0,
        "maxAmount": 200000.0,
        "minTermMonths": 6,
        "maxTermMonths": 60,
        "status": "ACTIVE",
        "description": "General personal consumer loan"
    },
    {
        "id": 6,
        "name": "Premium Consumer Loan",
        "type": "CONSUMER",
        "annualInterestRate": 0.0568,
        "minAmount": 50000.0,
        "maxAmount": 500000.0,
        "minTermMonths": 12,
        "maxTermMonths": 60,
        "status": "ACTIVE",
        "description": "Premium consumer loan for high-credit customers"
    }
]
```

---

### 2.2 新建贷款产品

| 属性 | 值 |
|------|-----|
| 方法 | `POST` |
| 路径 | `/api/products` |
| 说明 | 创建新的贷款产品配置 |

**请求体字段**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 产品名称 |
| type | string | 是 | 产品类型，见枚举 |
| annualInterestRate | decimal | 是 | 年利率（小数，如 `0.0688` = 6.88%） |
| minAmount | decimal | 是 | 最低贷款金额（元） |
| maxAmount | decimal | 是 | 最高贷款金额（元） |
| minTermMonths | int | 是 | 最短期限（月） |
| maxTermMonths | int | 是 | 最长期限（月） |
| status | string | 否 | 状态，默认 `ACTIVE` |
| description | string | 否 | 产品描述 |

**示例**

```bash
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "New Auto Loan 2026",
    "type": "AUTO",
    "annualInterestRate": 0.0549,
    "minAmount": 30000,
    "maxAmount": 600000,
    "minTermMonths": 12,
    "maxTermMonths": 60,
    "status": "ACTIVE",
    "description": "2026 new auto financing product"
  }'
```

```json
{
    "id": 9,
    "name": "New Auto Loan 2026",
    "type": "AUTO",
    "annualInterestRate": 0.0549,
    "minAmount": 30000.0,
    "maxAmount": 600000.0,
    "minTermMonths": 12,
    "maxTermMonths": 60,
    "status": "ACTIVE",
    "description": "2026 new auto financing product",
    "createdAt": "2026-04-02T10:00:00.000000",
    "updatedAt": "2026-04-02T10:00:00.000000"
}
```

---

### 2.3 获取产品详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/products/{id}` |
| 说明 | 根据产品 ID 返回完整产品信息 |

**Path 参数**

| 参数名 | 类型 | 说明 |
|--------|------|------|
| id | long | 产品 ID |

**示例**

```bash
curl http://localhost:8081/api/products/1
```

```json
{
    "id": 1,
    "name": "Personal Consumer Loan",
    "type": "CONSUMER",
    "annualInterestRate": 0.0688,
    "minAmount": 5000.0,
    "maxAmount": 200000.0,
    "minTermMonths": 6,
    "maxTermMonths": 60,
    "status": "ACTIVE",
    "description": "General personal consumer loan",
    "createdAt": "2026-04-02T02:25:18.827353",
    "updatedAt": "2026-04-02T02:25:18.827364"
}
```

---

### 2.4 更新贷款产品

| 属性 | 值 |
|------|-----|
| 方法 | `PUT` |
| 路径 | `/api/products/{id}` |
| 说明 | 更新指定产品的配置信息 |

**示例**

```bash
curl -X PUT http://localhost:8081/api/products/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Personal Consumer Loan v2",
    "type": "CONSUMER",
    "annualInterestRate": 0.0668,
    "minAmount": 5000,
    "maxAmount": 300000,
    "minTermMonths": 6,
    "maxTermMonths": 60,
    "status": "ACTIVE",
    "description": "Updated consumer loan"
  }'
```

```json
{
    "id": 1,
    "name": "Personal Consumer Loan v2",
    "annualInterestRate": 0.0668,
    "maxAmount": 300000.0,
    "status": "ACTIVE",
    "updatedAt": "2026-04-02T10:10:00.000000"
}
```

---

### 2.5 计算月供（EMI）

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/products/{id}/calculate` |
| 说明 | 基于产品利率计算等额还款月供。**PL2 正确公式**：`EMI = P × r × (1+r)^n / ((1+r)^n - 1)`，其中 `r = 年利率 / 12`（月利率）。VT Bug1：`(1+r)^n` 中底数误用年利率而非月利率。 |

**Path 参数**

| 参数名 | 类型 | 说明 |
|--------|------|------|
| id | long | 产品 ID |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| amount | decimal | 是 | 贷款本金（元） |
| termMonths | int | 是 | 贷款期限（月） |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| productId | long | 产品 ID |
| productName | string | 产品名称 |
| amount | decimal | 贷款本金 |
| termMonths | int | 期限月数 |
| annualInterestRate | decimal | 年利率 |
| monthlyPayment | decimal | 月供（EMI，元） |
| totalPayment | decimal | 还款总额（元） |
| totalInterest | decimal | 总利息（元） |

**示例**

```bash
# PL2：正确的月供计算
curl "http://localhost:8081/api/products/1/calculate?amount=80000&termMonths=24"

# VT：Bug1 导致月供计算错误
curl "http://localhost:8082/api/products/1/calculate?amount=80000&termMonths=24"
```

```json
// PL2 正确结果（月利率 = 6.88%/12 = 0.5733%）
{
    "productId": 1,
    "productName": "Personal Consumer Loan",
    "amount": 80000,
    "termMonths": 24,
    "annualInterestRate": 0.0688,
    "monthlyPayment": 3577.46,
    "totalPayment": 85858.94,
    "totalInterest": 5858.94
}

// VT Bug1 错误结果（底数误用年利率 6.88%）
{
    "monthlyPayment": 575.15,
    "totalPayment": 13803.6,
    "totalInterest": -66196.4
}
```

---

### 2.6 产品统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/products/stats` |
| 说明 | 按类型和状态分组统计产品数量 |

**示例**

```bash
curl http://localhost:8081/api/products/stats
```

```json
{
    "totalProducts": 8,
    "byType": {
        "AUTO": 2,
        "BUSINESS": 2,
        "CONSUMER": 2,
        "EMERGENCY": 1,
        "MORTGAGE": 1
    },
    "byStatus": {
        "ACTIVE": 6,
        "INACTIVE": 2
    }
}
```

---

## Module 3：贷款申请 `/api/applications`

### 3.1 获取申请分页列表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/applications` |
| 说明 | 分页查询贷款申请，支持按状态和客户过滤。**PL2**：默认按 `createdAt DESC`（最新在前）。**VT Bug4**：排序改为 `ASC`（最旧在前）。 |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| page | int | 否 | 页码，默认 0 |
| size | int | 否 | 每页条数，默认 10 |
| status | string | 否 | 按申请状态过滤 |
| customerId | long | 否 | 按客户 ID 过滤 |

**示例**

```bash
curl "http://localhost:8081/api/applications?page=0&size=3&status=DISBURSED"
```

```json
{
    "content": [
        {
            "id": 12,
            "customer": { "id": 15, "name": "Pan Yu" },
            "product": { "id": 6, "name": "Premium Consumer Loan" },
            "requestedAmount": 200000.0,
            "termMonths": 36,
            "status": "UNDER_REVIEW",
            "purpose": "Investment",
            "approvedAmount": null,
            "approvedRate": null,
            "createdAt": "2026-04-02T02:25:18.852939"
        }
    ],
    "totalElements": 4,
    "totalPages": 2,
    "page": 0,
    "size": 3
}
```

---

### 3.2 提交贷款申请

| 属性 | 值 |
|------|-----|
| 方法 | `POST` |
| 路径 | `/api/applications` |
| 说明 | 提交新贷款申请，状态自动设为 `SUBMITTED`，提交时间自动记录 |

**请求体字段**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| customerId | long | 是 | 申请人客户 ID |
| productId | long | 是 | 申请的贷款产品 ID |
| requestedAmount | decimal | 是 | 申请金额（元） |
| termMonths | int | 是 | 申请期限（月） |
| purpose | string | 否 | 贷款用途描述 |

**示例**

```bash
curl -X POST http://localhost:8081/api/applications \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": 1,
    "productId": 1,
    "requestedAmount": 50000,
    "termMonths": 12,
    "purpose": "Home decoration"
  }'
```

```json
{
    "id": 13,
    "customer": { "id": 1, "name": "Zhang Wei" },
    "product": { "id": 1, "name": "Personal Consumer Loan" },
    "requestedAmount": 50000.0,
    "termMonths": 12,
    "status": "SUBMITTED",
    "purpose": "Home decoration",
    "submittedAt": "2026-04-02T10:00:00.000000",
    "createdAt": "2026-04-02T10:00:00.000000"
}
```

---

### 3.3 获取申请详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/applications/{id}` |
| 说明 | 根据申请 ID 返回完整申请信息，含客户和产品的嵌套对象 |

**示例**

```bash
curl http://localhost:8081/api/applications/1
```

```json
{
    "id": 1,
    "customer": {
        "id": 1,
        "name": "Zhang Wei",
        "phone": "13800000001",
        "creditScore": 850,
        "status": "ACTIVE"
    },
    "product": {
        "id": 1,
        "name": "Personal Consumer Loan",
        "annualInterestRate": 0.0688
    },
    "requestedAmount": 50000.0,
    "termMonths": 24,
    "status": "DRAFT",
    "purpose": "Home renovation",
    "rejectionReason": null,
    "approvedAmount": null,
    "approvedRate": null,
    "submittedAt": null,
    "decidedAt": null,
    "createdAt": "2026-04-02T02:25:18.837121"
}
```

---

### 3.4 更新申请状态（审批流转）

| 属性 | 值 |
|------|-----|
| 方法 | `PUT` |
| 路径 | `/api/applications/{id}/status` |
| 说明 | 推进申请状态流转。审批通过或放款时需提供 `approvedAmount` 和 `approvedRate`；拒绝时需提供 `rejectionReason`。 |

**状态流转规则**

```
DRAFT → SUBMITTED → UNDER_REVIEW → APPROVED → DISBURSED
                                  ↘ REJECTED
         ↘ CANCELLED（DRAFT/SUBMITTED 可取消，见接口 3.5）
```

**请求体字段**

| 字段 | 类型 | 条件必填 | 说明 |
|------|------|---------|------|
| status | string | 是 | 目标状态 |
| approvedAmount | decimal | APPROVED/DISBURSED 时必填 | 批准金额（元） |
| approvedRate | decimal | APPROVED/DISBURSED 时必填 | 批准年利率（小数） |
| rejectionReason | string | REJECTED 时必填 | 拒绝原因描述 |

**示例**

```bash
# 审批通过
curl -X PUT http://localhost:8081/api/applications/2/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "APPROVED",
    "approvedAmount": 80000,
    "approvedRate": 0.0688
  }'
```

```json
{
    "id": 2,
    "status": "APPROVED",
    "approvedAmount": 80000.0,
    "approvedRate": 0.0688,
    "decidedAt": "2026-04-02T10:15:00.000000"
}
```

---

### 3.5 取消申请

| 属性 | 值 |
|------|-----|
| 方法 | `DELETE` |
| 路径 | `/api/applications/{id}` |
| 说明 | 取消贷款申请。**仅限 `DRAFT` 或 `SUBMITTED` 状态**的申请可以取消，其他状态返回错误。 |

**示例**

```bash
curl -X DELETE http://localhost:8081/api/applications/1
```

```json
{
    "message": "Application cancelled",
    "id": 1
}
```

---

### 3.6 获取申请对应的风险评估

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/applications/{id}/risk` |
| 说明 | 返回该申请对应的风险评估记录 |

**示例**

```bash
curl http://localhost:8081/api/applications/1/risk
```

```json
{
    "id": 1,
    "riskScore": 85.0,
    "riskGrade": "A",
    "recommendedRate": 0.0688,
    "recommendedAmount": 50000.0,
    "dtiRatio": 0.35,
    "fraudFlag": false,
    "assessmentNotes": "Automated risk assessment",
    "assessedAt": "2026-04-02T02:25:18.854476"
}
```

---

### 3.7 获取客户的所有申请

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/{customerId}/applications` |
| 说明 | 返回指定客户的全部申请记录，按创建时间降序排列（不分页） |

**示例**

```bash
curl http://localhost:8081/api/customers/1/applications
```

```json
[
    {
        "id": 6,
        "requestedAmount": 100000.0,
        "termMonths": 24,
        "status": "DISBURSED",
        "purpose": "Car purchase"
    },
    {
        "id": 1,
        "requestedAmount": 50000.0,
        "termMonths": 24,
        "status": "DRAFT",
        "purpose": "Home renovation"
    }
]
```

---

### 3.8 申请汇总统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/applications/stats` |
| 说明 | 返回各状态申请数量及审批率。**PL2 正确**：审批率 = (APPROVED + DISBURSED) / (APPROVED + DISBURSED + REJECTED) × 100。**VT Bug7**：分母改为所有申请总数，导致审批率偏低。 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| total | long | 申请总数 |
| byStatus | object | 各状态的申请数量 |
| approvalRate | double | 审批通过率（%） |
| avgApprovedAmount | double | 已批准申请的平均放款金额（元） |

**示例**

```bash
curl http://localhost:8081/api/applications/stats
```

```json
{
    "total": 12,
    "byStatus": {
        "DRAFT": 1,
        "SUBMITTED": 1,
        "UNDER_REVIEW": 2,
        "APPROVED": 2,
        "REJECTED": 2,
        "DISBURSED": 4,
        "CANCELLED": 0
    },
    "approvalRate": 75.0,
    "avgApprovedAmount": 242500.0
}
```

---

## Module 4：贷款账户 `/api/accounts`

### 4.1 获取账户分页列表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts` |
| 说明 | 分页查询贷款账户，支持按状态和客户过滤 |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| page | int | 否 | 页码，默认 0 |
| size | int | 否 | 每页条数，默认 10 |
| status | string | 否 | 账户状态：`ACTIVE` `OVERDUE` `CLOSED` `WRITTEN_OFF` |
| customerId | long | 否 | 按客户 ID 过滤 |

**示例**

```bash
curl "http://localhost:8081/api/accounts?page=0&size=5&status=ACTIVE"
```

```json
{
    "content": [
        {
            "id": 1,
            "principalAmount": 100000.0,
            "annualInterestRate": 0.0688,
            "termMonths": 24,
            "monthlyPayment": 4471.82,
            "outstandingPrincipal": 70000.0,
            "startDate": "2025-10-02",
            "endDate": "2027-10-02",
            "nextPaymentDate": "2026-04-07",
            "status": "ACTIVE"
        }
    ],
    "totalElements": 4,
    "totalPages": 1,
    "page": 0,
    "size": 5
}
```

---

### 4.2 获取账户详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts/{id}` |
| 说明 | 返回完整账户信息，包含嵌套的申请和客户信息 |

**示例**

```bash
curl http://localhost:8081/api/accounts/1
```

```json
{
    "id": 1,
    "application": {
        "id": 6,
        "requestedAmount": 100000.0,
        "termMonths": 24,
        "status": "DISBURSED",
        "approvedAmount": 100000.0,
        "approvedRate": 0.0688
    },
    "principalAmount": 100000.0,
    "annualInterestRate": 0.0688,
    "termMonths": 24,
    "monthlyPayment": 4471.82,
    "outstandingPrincipal": 70000.0,
    "startDate": "2025-10-02",
    "endDate": "2027-10-02",
    "nextPaymentDate": "2026-04-07",
    "status": "ACTIVE",
    "createdAt": "2026-04-02T02:25:18.870952"
}
```

---

### 4.3 获取还款计划表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts/{id}/schedule` |
| 说明 | 返回账户完整逐期还款计划。**PL2 正确**：每期利息基于**期初未还本金**（递减）。**VT Bug9**：改用简单利息（每期利息固定 = 原始本金 × 月利率）。 |

**响应字段（每期）**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | long | 计划记录 ID |
| periodNumber | int | 期次（从 1 开始） |
| totalDue | decimal | 本期应还合计（= EMI，元） |
| principalDue | decimal | 本期应还本金（元） |
| interestDue | decimal | 本期应还利息（元） |
| balance | decimal | 本期还款后剩余本金（元） |
| dueDate | date | 本期到期日（yyyy-MM-dd） |
| status | string | 计划状态 |

**示例**

```bash
# PL2：摊销利息（每期递减）
curl http://localhost:8081/api/accounts/1/schedule

# VT：Bug9 简单利息（每期固定）
curl http://localhost:8082/api/accounts/1/schedule
```

```json
// PL2 正确（前 3 期，利息逐期递减）
[
    { "periodNumber": 1, "totalDue": 4471.82, "principalDue": 3898.49, "interestDue": 573.33, "balance": 96101.51, "dueDate": "2025-11-02" },
    { "periodNumber": 2, "totalDue": 4471.82, "principalDue": 3920.84, "interestDue": 550.98, "balance": 92180.67, "dueDate": "2025-12-02" },
    { "periodNumber": 3, "totalDue": 4471.82, "principalDue": 3943.32, "interestDue": 528.50, "balance": 88237.35, "dueDate": "2026-01-02" }
]

// VT Bug9（前 3 期，利息固定 = 100000 × 0.0688/12 = 573.33）
[
    { "periodNumber": 1, "totalDue": 4471.82, "principalDue": 3898.49, "interestDue": 573.33, "balance": 96101.51 },
    { "periodNumber": 2, "totalDue": 4471.82, "principalDue": 3898.49, "interestDue": 573.33, "balance": 92202.98 },
    { "periodNumber": 3, "totalDue": 4471.82, "principalDue": 3898.49, "interestDue": 573.33, "balance": 88304.45 }
]
```

---

### 4.4 获取账户摘要

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts/{id}/summary` |
| 说明 | 统计账户已还和未还金额。**VT Bug6**：响应中缺少 `totalInterestPaid` 字段。 |

**响应字段**

| 字段 | 类型 | 说明 | VT Bug6 |
|------|------|------|---------|
| accountId | long | 账户 ID | 正常 |
| principalAmount | decimal | 原始贷款本金（元） | 正常 |
| outstandingPrincipal | decimal | 当前未还本金（元） | 正常 |
| monthlyPayment | decimal | 月供 EMI（元） | 正常 |
| totalAmountPaid | decimal | 已还总金额（元） | 正常 |
| totalPrincipalPaid | decimal | 已还本金合计（元） | 正常 |
| **totalInterestPaid** | decimal | **已还利息合计（元）** | **❌ 缺失** |
| paidPeriods | int | 已还期数 | 正常 |
| remainingPeriods | int | 剩余期数 | 正常 |
| termMonths | int | 总期数 | 正常 |
| annualInterestRate | decimal | 年利率 | 正常 |
| status | string | 账户状态 | 正常 |
| startDate | date | 贷款起始日 | 正常 |
| endDate | date | 贷款到期日 | 正常 |

**示例**

```bash
curl http://localhost:8081/api/accounts/1/summary
```

```json
{
    "accountId": 1,
    "principalAmount": 100000.0,
    "outstandingPrincipal": 70000.0,
    "monthlyPayment": 4471.82,
    "totalAmountPaid": 13415.46,
    "totalPrincipalPaid": 11695.47,
    "totalInterestPaid": 1719.99,
    "paidPeriods": 3,
    "remainingPeriods": 21,
    "termMonths": 24,
    "annualInterestRate": 0.0688,
    "status": "ACTIVE",
    "startDate": "2025-10-02",
    "endDate": "2027-10-02"
}
```

---

### 4.5 获取客户的所有账户

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/customers/{customerId}/accounts` |
| 说明 | 返回指定客户名下的全部贷款账户（不分页） |

**示例**

```bash
curl http://localhost:8081/api/customers/1/accounts
```

```json
[
    {
        "id": 1,
        "principalAmount": 100000.0,
        "annualInterestRate": 0.0688,
        "termMonths": 24,
        "monthlyPayment": 4471.82,
        "outstandingPrincipal": 70000.0,
        "status": "ACTIVE",
        "startDate": "2025-10-02",
        "endDate": "2027-10-02"
    }
]
```

---

### 4.6 账户资产组合统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts/stats` |
| 说明 | 返回贷款账户组合统计。**PL2 正确**：平均未还额 = 总未还额 / **所有**账户数。**VT Bug10**：分母仅统计 ACTIVE 账户，导致平均值偏高。 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| totalAccounts | long | 贷款账户总数 |
| activeCount | long | ACTIVE 状态账户数 |
| overdueCount | long | OVERDUE 状态账户数 |
| totalOutstandingPrincipal | decimal | 所有账户未还本金总额（元） |
| avgOutstandingPrincipal | decimal | 平均未还本金（元，PL2 分母含 OVERDUE，VT Bug10 分母仅 ACTIVE） |

**示例**

```bash
# PL2：avgOutstanding = 863000 / 5 = 172600
curl http://localhost:8081/api/accounts/stats

# VT Bug10：avgOutstanding = 863000 / 4 = 215750（分母排除了 1 个 OVERDUE 账户）
curl http://localhost:8082/api/accounts/stats
```

```json
// PL2 正确
{
    "totalAccounts": 5,
    "overdueCount": 1,
    "totalOutstandingPrincipal": 863000.0,
    "avgOutstandingPrincipal": 172600.0,
    "activeCount": 4
}

// VT Bug10
{
    "totalAccounts": 5,
    "overdueCount": 1,
    "totalOutstandingPrincipal": 863000.0,
    "avgOutstandingPrincipal": 215750.0,
    "activeCount": 4
}
```

---

## Module 5：还款管理 `/api/repayments`

### 5.1 获取还款记录列表

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/repayments` |
| 说明 | 查询还款记录，支持按账户或状态过滤（不分页） |

**Query 参数**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| accountId | long | 否 | 按贷款账户 ID 过滤 |
| status | string | 否 | 还款状态：`ON_TIME` `LATE` `PARTIAL` |

**示例**

```bash
curl "http://localhost:8081/api/repayments?accountId=1"
```

```json
[
    {
        "id": 3,
        "amount": 4471.82,
        "principalPaid": 3943.32,
        "interestPaid": 528.50,
        "paymentDate": "2026-03-02",
        "periodNumber": 3,
        "status": "ON_TIME",
        "paymentMethod": "BANK_TRANSFER"
    },
    {
        "id": 2,
        "amount": 4471.82,
        "principalPaid": 3920.84,
        "interestPaid": 550.98,
        "paymentDate": "2026-02-02",
        "periodNumber": 2,
        "status": "ON_TIME",
        "paymentMethod": "BANK_TRANSFER"
    }
]
```

---

### 5.2 记录还款

| 属性 | 值 |
|------|-----|
| 方法 | `POST` |
| 路径 | `/api/repayments` |
| 说明 | 录入一笔还款。系统自动计算本期利息（= 当前未还本金 × 月利率）和本金偿还额，并更新账户未还余额。 |

**请求体字段**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| accountId | long | 是 | 还款归属的贷款账户 ID |
| amount | decimal | 是 | 实际还款金额（元） |
| paymentMethod | string | 否 | 还款方式，默认 `BANK_TRANSFER` |

**示例**

```bash
curl -X POST http://localhost:8081/api/repayments \
  -H "Content-Type: application/json" \
  -d '{
    "accountId": 1,
    "amount": 4471.82,
    "paymentMethod": "BANK_TRANSFER"
  }'
```

```json
{
    "id": 14,
    "amount": 4471.82,
    "principalPaid": 4071.82,
    "interestPaid": 400.00,
    "paymentDate": "2026-04-02",
    "periodNumber": 4,
    "status": "ON_TIME",
    "paymentMethod": "BANK_TRANSFER",
    "createdAt": "2026-04-02T10:20:00.000000"
}
```

---

### 5.3 获取还款记录详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/repayments/{id}` |
| 说明 | 根据还款记录 ID 返回单条还款详情 |

**示例**

```bash
curl http://localhost:8081/api/repayments/1
```

```json
{
    "id": 1,
    "amount": 4471.82,
    "principalPaid": 3898.49,
    "interestPaid": 573.33,
    "paymentDate": "2026-01-02",
    "periodNumber": 1,
    "status": "ON_TIME",
    "paymentMethod": "BANK_TRANSFER",
    "createdAt": "2026-04-02T02:25:18.997449"
}
```

---

### 5.4 获取账户的所有还款记录

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/accounts/{accountId}/repayments` |
| 说明 | 返回指定账户的全部还款历史，按还款日期降序排列（不分页） |

**示例**

```bash
curl http://localhost:8081/api/accounts/1/repayments
```

```json
[
    {
        "id": 3,
        "amount": 4471.82,
        "principalPaid": 3943.32,
        "interestPaid": 528.50,
        "paymentDate": "2026-03-02",
        "periodNumber": 3,
        "status": "ON_TIME"
    },
    {
        "id": 2,
        "amount": 4471.82,
        "principalPaid": 3920.84,
        "interestPaid": 550.98,
        "paymentDate": "2026-02-02",
        "periodNumber": 2,
        "status": "ON_TIME"
    },
    {
        "id": 1,
        "amount": 4471.82,
        "principalPaid": 3898.49,
        "interestPaid": 573.33,
        "paymentDate": "2026-01-02",
        "periodNumber": 1,
        "status": "ON_TIME"
    }
]
```

---

### 5.5 还款汇总统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/repayments/stats` |
| 说明 | 返回全平台还款统计数据 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| totalRepayments | long | 还款记录总条数 |
| totalAmountRepaid | decimal | 历史累计还款总额（元） |
| onTimeRate | double | 按时还款率（%，ON_TIME 条数 / 总条数 × 100） |
| avgRepaymentAmount | decimal | 平均每笔还款金额（元） |

**示例**

```bash
curl http://localhost:8081/api/repayments/stats
```

```json
{
    "totalRepayments": 13,
    "totalAmountRepaid": 51341.94,
    "onTimeRate": 92.31,
    "avgRepaymentAmount": 3949.38
}
```

---

## Module 6：风险评估 `/api/risk`

### 6.1 获取所有风险评估记录

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/risk/assessments` |
| 说明 | 返回所有已存储的风险评估记录（每条申请对应一条，不分页） |

**示例**

```bash
curl http://localhost:8081/api/risk/assessments
```

```json
[
    {
        "id": 1,
        "riskScore": 85.0,
        "riskGrade": "A",
        "recommendedRate": 0.0688,
        "recommendedAmount": 50000.0,
        "dtiRatio": 0.35,
        "fraudFlag": false,
        "assessmentNotes": "Automated risk assessment",
        "assessedAt": "2026-04-02T02:25:18.854476"
    }
]
```

---

### 6.2 获取风险评估详情

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/risk/assessments/{id}` |
| 说明 | 根据风险评估 ID 返回详情 |

**示例**

```bash
curl http://localhost:8081/api/risk/assessments/1
```

```json
{
    "id": 1,
    "riskScore": 85.0,
    "riskGrade": "A",
    "recommendedRate": 0.0688,
    "recommendedAmount": 50000.0,
    "dtiRatio": 0.35,
    "fraudFlag": false,
    "assessmentNotes": "Automated risk assessment",
    "assessedAt": "2026-04-02T02:25:18.854476",
    "createdAt": "2026-04-02T02:25:18.854470"
}
```

---

### 6.3 实时风险计算（不落库）

| 属性 | 值 |
|------|-----|
| 方法 | `POST` |
| 路径 | `/api/risk/calculate` |
| 说明 | 纯计算接口，不写入数据库。输入客户财务指标，返回风险评分、等级和推荐利率。 |

**评分算法（PL2 正确实现）**

```
风险分 =
  (creditScore - 300) / 650 × 40   ← 信用分项（满分40）
  + (1 - DTI) × 30                  ← DTI项（满分30，DTI越低越好）
  + min(monthlyIncome/20000, 1) × 20 ← 收入项（满分20）
  + 就业类型分                        ← 就业项（满分10）

DTI（负债收入比）= (existingMonthlyDebt + newMonthlyPayment) / monthlyIncome
就业类型分：EMPLOYED=10, SELF_EMPLOYED=6, FREELANCE=5, UNEMPLOYED=3

风险等级：≥80=A, ≥65=B, ≥50=C, ≥35=D, <35=E
推荐利率加成：A+0%, B+0.5%, C+1.5%, D+3.0%, E+5.0%
```

> **VT Bug5**：DTI 计算漏掉 `newMonthlyPayment`，仅用 `existingMonthlyDebt / monthlyIncome`，导致 DTI 偏低，风险分偏高。
>
> **VT Bug8**：A 级阈值从 80 降至 75，75–79 分段的客户被错误升级为 A 级。
>
> **VT Bug2**：B 级利率加成写成 `0.050`（+5%）而非 `0.005`（+0.5%）。

**请求体字段**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| creditScore | number | 是 | 信用分（300–950） |
| monthlyIncome | number | 是 | 月收入（元） |
| existingMonthlyDebt | number | 否 | 现有月度债务还款（元），默认 0 |
| newMonthlyPayment | number | 否 | 本次申请的预计月供（元），默认 0 |
| employmentType | string | 否 | 就业类型，默认 `EMPLOYED` |
| requestedAmount | number | 否 | 申请金额（元），用于推荐额度 |
| baseRate | number | 否 | 产品基准年利率，默认 0.0688 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| riskScore | decimal | 风险综合评分（0–100） |
| riskGrade | string | 风险等级（A–E） |
| dtiRatio | decimal | 负债收入比 |
| recommendedRate | decimal | 推荐年利率（基准利率 + 等级加成） |
| recommendedAmount | decimal | 推荐放款金额（元） |
| creditComponent | decimal | 信用分分项得分 |
| dtiComponent | decimal | DTI 分项得分 |
| incomeComponent | decimal | 收入分项得分 |
| employmentComponent | decimal | 就业分项得分 |

**示例**

```bash
# 场景1：优质客户（grade A）
curl -X POST http://localhost:8081/api/risk/calculate \
  -H "Content-Type: application/json" \
  -d '{
    "creditScore": 750,
    "monthlyIncome": 20000,
    "existingMonthlyDebt": 2000,
    "newMonthlyPayment": 3000,
    "employmentType": "EMPLOYED",
    "requestedAmount": 100000,
    "baseRate": 0.0688
  }'
```

```json
{
    "riskScore": 80.19,
    "riskGrade": "A",
    "dtiRatio": 0.2500,
    "recommendedRate": 0.0688,
    "recommendedAmount": 100000.00,
    "creditComponent": 27.69,
    "dtiComponent": 22.50,
    "incomeComponent": 20.00,
    "employmentComponent": 10.00
}
```

```bash
# 场景2：中等客户（grade B，可测 Bug2 和 Bug8）
curl -X POST http://localhost:8081/api/risk/calculate \
  -H "Content-Type: application/json" \
  -d '{
    "creditScore": 700,
    "monthlyIncome": 12000,
    "existingMonthlyDebt": 0,
    "newMonthlyPayment": 0,
    "employmentType": "EMPLOYED",
    "requestedAmount": 50000,
    "baseRate": 0.0688
  }'
```

```json
// PL2 正确（score=76.62 → grade B → rate=0.0688+0.005=0.0738）
{
    "riskScore": 76.62,
    "riskGrade": "B",
    "dtiRatio": 0.0000,
    "recommendedRate": 0.0738,
    "creditComponent": 24.62,
    "dtiComponent": 30.00,
    "incomeComponent": 12.00,
    "employmentComponent": 10.00
}

// VT Bug8（score=76.62 → grade A，因阈值降为75 → rate=0.0688）
{
    "riskScore": 76.62,
    "riskGrade": "A",
    "recommendedRate": 0.0688
}
```

---

### 6.4 风险评估统计

| 属性 | 值 |
|------|-----|
| 方法 | `GET` |
| 路径 | `/api/risk/stats` |
| 说明 | 返回历史风险评估的统计汇总 |

**响应字段**

| 字段 | 类型 | 说明 |
|------|------|------|
| totalAssessments | long | 风险评估记录总数 |
| byGrade | object | 各风险等级的评估数量 |
| avgRiskScore | double | 所有评估的平均风险分 |
| fraudFlaggedCount | long | 标记为疑似欺诈的评估数量 |

**示例**

```bash
curl http://localhost:8081/api/risk/stats
```

```json
{
    "totalAssessments": 12,
    "byGrade": {
        "A": 4,
        "B": 4,
        "C": 1,
        "D": 2,
        "E": 1
    },
    "avgRiskScore": 66.83,
    "fraudFlaggedCount": 1
}
```

---

## VT 环境 10 个 Bug 速查表

| # | Bug 描述 | 影响接口 | PL2 正确 | VT 错误 |
|---|---------|---------|---------|---------|
| 1 | EMI 公式中指数底数用年利率代替月利率 | `GET /api/products/{id}/calculate` | monthlyPayment=3577.46 | monthlyPayment=575.15 |
| 2 | B 级风险利率加成多一位小数 | `POST /api/risk/calculate` | B 级 rate+0.005 | B 级 rate+0.050 |
| 3 | 分页响应 totalElements 返回当前页条数 | `GET /api/customers` | totalElements=15 | totalElements=5 |
| 4 | 申请列表默认排序改为正序（旧的在前） | `GET /api/applications` | 最新 ID 在前 | 最旧 ID 在前 |
| 5 | DTI 计算遗漏本次申请月供 | `POST /api/risk/calculate` | DTI=0.25 | DTI=0.10 |
| 6 | 账户摘要删除 totalInterestPaid 字段 | `GET /api/accounts/{id}/summary` | 字段存在 | 字段缺失 |
| 7 | 审批率分母用所有申请代替已决申请 | `GET /api/applications/stats` | approvalRate=75.0% | approvalRate=50.0% |
| 8 | A 级风险等级阈值从 80 降到 75 | `POST /api/risk/calculate` | ≥80=A | ≥75=A |
| 9 | 还款计划用简单利息（固定）代替摊销利息 | `GET /api/accounts/{id}/schedule` | 第2期 interest=550.98 | 第2期 interest=573.33 |
| 10 | 平均未还额分母仅计 ACTIVE 账户 | `GET /api/accounts/stats` | avg=172600.0 | avg=215750.0 |

---

## 预置测试数据概览

| 数据类型 | 数量 | 备注 |
|---------|------|------|
| 客户 | 15 | A–E 各风险等级，含 BLACKLISTED(1) 和 FROZEN(1) |
| 贷款产品 | 8 | 覆盖所有类型，含 INACTIVE(2) |
| 贷款申请 | 12 | 覆盖所有状态流：DRAFT/SUBMITTED/UNDER_REVIEW/APPROVED×2/REJECTED×2/DISBURSED×4/CANCELLED |
| 贷款账户 | 5 | 4 个 ACTIVE + 1 个 OVERDUE（用于触发 Bug10） |
| 还款记录 | 13 | 每账户 2–3 条，含 1 条 LATE 记录 |
| 风险评估 | 12 | 每条申请对应一条，含 1 条欺诈标记 |

---

*文档生成时间：2026-04-02*
*适用版本：n-lsft-pl2 v1.0.0 / n-lsft-vt v1.0.0*
