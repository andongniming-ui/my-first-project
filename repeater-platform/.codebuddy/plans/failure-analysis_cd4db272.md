---
name: failure-analysis
overview: 为录制回放平台增加失败原因智能分类分析功能，自动将回放失败分为"环境/数据问题"和"真正的Bug"两大类，帮助用户快速定位问题根因。
design:
  architecture:
    framework: vue
  styleKeywords:
    - Data Dashboard
    - Clean Layout
    - Information Hierarchy
    - Semantic Colors
  fontSystem:
    fontFamily: PingFang SC, -apple-system, sans-serif
    heading:
      size: 18px
      weight: 600
    subheading:
      size: 14px
      weight: 500
    body:
      size: 13px
      weight: 400
  colorSystem:
    primary:
      - "#1677FF"
      - "#18A058"
      - "#F0A020"
    background:
      - "#FFFFFF"
      - "#F5F7FA"
    text:
      - "#333333"
      - "#666666"
      - "#999999"
    functional:
      - "#F0A020"
      - "#D03050"
      - "#8A2BE2"
todos:
  - id: backend-failure-analyzer
    content: 新增 backend/utils/failure_analyzer.py 失败分类引擎
    status: completed
  - id: db-schema-migration
    content: 数据库模型新增字段 + Schema 更新 + _replay_one 集成分类
    status: completed
    dependencies:
      - backend-failure-analyzer
  - id: backend-analysis-api
    content: 新增 GET /replays/{job_id}/failure-analysis 聚合分析端点
    status: completed
    dependencies:
      - db-schema-migration
  - id: frontend-api-types
    content: 前端 API 层新增 failureAnalysis 接口和类型定义
    status: completed
    dependencies:
      - backend-analysis-api
  - id: frontend-analysis-panel
    content: ResultOverview.vue 新增失败分析面板、表格列和筛选
    status: completed
    dependencies:
      - frontend-api-types
---

## Product Overview

为录制回放平台增加"失败分析"能力，帮助用户快速判断回放失败的根本原因：是数据问题（录制数据不匹配/动态字段）、环境问题（网络不通/服务异常）、还是真正的业务 Bug（响应结构或值发生了非预期变化）。

## Core Features

- **失败原因自动分类**：在回放执行时自动分析每条失败结果，将失败归入具体类别（环境异常/数据不匹配/业务差异/性能异常/断言失败），将分类结果持久化到数据库
- **失败原因分析汇总 API**：提供后端接口，对整个 Job 的失败结果按类别聚合统计，返回每类的数量、占比和典型样例
- **前端失败分析面板**：在回放结果页面（ResultOverview.vue）新增"失败分析"卡片，展示失败原因分布饼图和分类详情列表，支持按类别筛选
- **前端表格增加失败原因列**：在逐条结果表格中增加"失败原因"列，直接显示每条失败的具体原因和建议

## Tech Stack

- 后端：Python + FastAPI + SQLAlchemy（现有）
- 前端：Vue 3 + Naive UI + ECharts（图表）+ TypeScript（现有）

## Implementation Approach

### 核心策略：基于已有数据在回放时实时分类 + 纯计算聚合（无需新建数据库表）

**失败分类体系设计**：

| 分类 | 判定条件 | 含义 |
| --- | --- | --- |
| `ENV_ERROR` | status=ERROR 且 error_message 非空 | 环境问题：网络不通、目标服务异常 |
| `DATA_MISMATCH` | status=FAIL，diff_json 仅有 values_changed 且变化字段是典型动态字段（id/timestamp/requestId/uuid等），或 diff_score 极低（<0.05） | 数据问题：动态字段变化，非业务逻辑问题 |
| `PERF_ANOMALY` | assertion_results 中有 type=perf_threshold 且 passed=False | 性能异常：响应时间超阈值 |
| `ASSERTION_FAIL` | status=FAIL，有断言失败但 diff_score=0 | 断言失败：响应一致但断言规则未满足 |
| `BUSINESS_DIFF` | status=FAIL，不属于以上任何情况（含结构变化 type_changes、字段增删等） | 真正的业务差异/Bug |


**建议文案**（前端展示用）：

- ENV_ERROR: "环境异常 -- 目标服务不可达或网络错误，请检查环境配置"
- DATA_MISMATCH: "疑似数据差异 -- 差异集中在动态字段（如ID/时间戳），建议添加忽略规则"
- PERF_ANOMALY: "性能异常 -- 响应时间超出阈值，请关注服务性能"
- ASSERTION_FAIL: "断言失败 -- 响应内容与录制一致，但断言规则未通过"
- BUSINESS_DIFF: "业务差异 -- 响应结构或数据值发生变化，可能存在真正的Bug"

### 后端改动

1. **新增 `backend/utils/failure_analyzer.py`**：纯函数模块，接收 ReplayResult 的关键字段，返回 `(category, reason, suggestion)` 元组。包含：

- `classify_failure(status, error_message, diff_json, diff_score, assertion_results)` -- 分类单条失败
- `analyze_failure_summary(results)` -- 聚合分析一批失败结果

2. **修改 `backend/api/v1/replays.py`**：

- 在 `_replay_one` 中保存 ReplayResult 之前调用 `classify_failure`，将结果存入现有 `error_message` 字段（或新增字段）
- 新增 `GET /{job_id}/failure-analysis` 端点，返回聚合分析结果

3. **数据库改动**：在 `replay_result` 表新增 `failure_category VARCHAR(32)` 和 `failure_reason TEXT` 两个字段（ nullable），用于持久化分类结果，避免每次请求重新计算。需要 Alembic 迁移。

### 前端改动

1. **修改 `frontend/src/api/replays.ts`**：新增 `failureAnalysis` API 调用方法和 `FailureAnalysis` 接口

2. **修改 `frontend/src/views/results/ResultOverview.vue`**：

- 在统计卡片和逐条结果之间新增"失败分析"n-card
- 卡片包含：失败原因分布图（ECharts 饼图）+ 分类统计表格 + 建议文案
- 筛选条件增加"失败原因"下拉框

3. **逐条结果表格新增"失败原因"列**：显示 failure_category 的中文标签，hover 展示建议文案

## Implementation Notes

- `classify_failure` 是纯函数，无副作用，易于单元测试
- 新增数据库字段 nullable，对已有数据无破坏性
- 失败分类在回放时一次性计算并持久化，查询时零开销
- 饼图使用 ECharts（项目前端已有 vite 构建体系，直接 npm add echarts）
- 对 PASS 状态的结果，failure_category 为 null

## Directory Structure

```
repeater-platform/
├── backend/
│   ├── utils/
│   │   └── failure_analyzer.py     # [NEW] 失败分类引擎，classify_failure + analyze_failure_summary
│   ├── models/
│   │   └── replay.py               # [MODIFY] ReplayResult 新增 failure_category, failure_reason 字段
│   ├── schemas/
│   │   └── replay.py               # [MODIFY] ReplayResultOut 新增 failure_category, failure_reason 字段
│   ├── api/v1/
│   │   └── replays.py              # [MODIFY] _replay_one 中调用分类；新增 failure-analysis 端点
│   └── tests/
│       └── test_failure_analyzer.py # [NEW] 失败分类引擎单元测试
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   │   └── replays.ts          # [MODIFY] 新增 failureAnalysis API 和 FailureAnalysis 接口
│   │   └── views/
│   │       └── results/
│   │           └── ResultOverview.vue # [MODIFY] 新增失败分析面板、表格列、筛选
│   └── package.json                # [MODIFY] 新增 echarts 依赖
```

## Design Style

采用现代数据仪表盘风格，以清晰的信息层次和数据可视化为核心，与现有 Naive UI 风格保持一致。

## Page Design

### 失败分析卡片（新增 n-card）

位于结果概览统计卡片与逐条结果表格之间。

**Block 1: 失败分析标题栏**

- 左侧标题"失败分析"
- 右侧刷新按钮

**Block 2: 分析总览（两栏布局）**

- 左栏：ECharts 饼图展示失败原因分布，配色方案使用语义色（环境异常=橙色，数据差异=蓝色，业务差异=红色，性能异常=紫色，断言失败=灰色）
- 右栏：分类统计列表，每行显示分类名称（带颜色标识圆点）、数量、占比进度条

**Block 3: 建议区域**

- 针对占比最高的失败类别，显示高亮建议卡片（n-alert 类型 info/warning），包含分类说明文案和操作建议

**Block 4: 表格增强**

- 在逐条结果表格中"状态"列后新增"失败原因"列
- 使用 n-tag 组件展示，按类别着色
- 筛选区域新增"失败原因"下拉框

## SubAgent

- **code-explorer**
- Purpose: 验证 ECharts 是否已在项目中使用，确认 alembic 迁移配置
- Expected outcome: 确认技术选型可行性，避免引入不必要的依赖