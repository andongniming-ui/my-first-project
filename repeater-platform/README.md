# 录制回放平台

基于 JVM-Sandbox Repeater（阿里开源）的通用 Java 流量录制回放管理平台。

## 架构

```
Vue 3 前端 (Naive UI) → FastAPI 后端 → JVM-Sandbox Repeater Agent（目标 JVM）
```

回放时直接向目标应用发 HTTP 请求，不经过 Repeater Agent：

```
录制：真实请求 → 目标 JVM（Repeater 拦截）→ 写文件 → SFTP 拉取 → 存 DB（基线）
回放：DB 取出请求 → httpx 直接 HTTP → 目标应用 → 响应 → deepdiff 对比基线
```

---

## 快速启动

**后端：**
```bash
cd backend
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

**前端：**
```bash
cd frontend
npm install
npm run dev
```

访问：http://localhost:5173

---

## 功能模块

| 模块 | 说明 |
|------|------|
| 数据总览 | ECharts 通过率趋势图 + 每日明细（倒序，最近在前），点击日期查看当日回放任务 |
| 应用管理 | 注册/编辑/删除被测 Java 应用，SSH 信息管理，Agent 挂载/卸载 |
| 录制中心 | 浏览录制条目，路径搜索，标签管理，批量删除，HAR 文件导入 |
| 测试用例库 | 将录制组合成可复用的测试用例，支持克隆，请求参数 JSON 可视化编辑 |
| 回放中心 | 发起回放任务，支持忽略字段推荐、Webhook 通知、并发控制 |
| 定时回放 | Cron 表达式驱动的定时回放，支持钉钉/企微通知 |
| 结果分析 | 逐条 diff 对比，diff_score 评分，一键导出 HTML 报告 |
| CI 集成 | 提供 REST API 供流水线直接触发回放并获取结果 |

---

## 完整使用流程

### 1. 注册应用

进入「应用管理」→「注册应用」，填写：

| 字段 | 说明 |
|------|------|
| 应用名称 | 随意，用于区分 |
| SSH Host | 目标服务器 IP（注意不要带空格） |
| SSH Port | 一般 22 |
| SSH User / 认证 | SSH 登录凭证，私钥路径填平台机器上的绝对路径 |
| JAR 文件名 | `jps -l` 里看到的 jar 名，用于发现 PID |
| Sandbox 安装路径 | 目标服务器上 Sandbox 的安装目录，例如 `/home/test/sandbox` |
| Repeater 端口 | 目标应用监听端口（如 8082），用于过滤录制数据 |
| Sandbox 管理端口 | 每个应用必须唯一（39393 / 39394 / 39395 ...），端口冲突会导致 Agent 挂载失败 |
| 录制文件目录 | 固定为 `{sandbox_home}/sandbox-module/repeater-data/record` |

点击「测试 SSH」验证连通性。

### 2. 配置并挂载 Agent

进入应用详情：

1. 点击「加载默认」获取 `repeater-config.json` 模板
2. 按需调整（HTTP/Dubbo/MyBatis 插件开关等）
3. 点击「保存」→「推送到主机」
4. 点击「发现 PID」找到 JVM 进程
5. 点击「挂载 Agent」将 Repeater 挂载到目标 JVM

> ⚠️ 目标应用每次重启后 PID 会变化，需重新「发现 PID」→「挂载 Agent」。

### 3. 录制流量

**重要：每次开始录制前，后端会自动清空远端录制目录，防止旧数据污染。**

1. 在应用详情或录制中心点击「+ 开始录制」
2. 向被测应用发送真实请求（curl / postman / 线上流量均可）
3. 点击「停止录制」，后端自动通过 SFTP 拉取文件并解析入库
4. 等待会话状态变为 `DONE`，即可在「录制中心」查看

**HAR 文件导入（替代方案）：** 在录制中心点击「导入 HAR」，选择应用和从 Chrome DevTools 导出的 `.har` 文件，平台自动创建录制会话并批量导入 HTTP 请求条目。

### 4. 整理测试用例

1. 在「录制中心」勾选需要的录制条目（支持路径搜索、标签过滤）
2. 点击「加入测试用例」，选择已有用例或新建
3. 在「测试用例库」查看用例详情，可移除单条录制
4. 在用例详情中可对录制的请求体 JSON 进行编辑（点击「格式化 JSON」可美化显示）
5. 点击「复制」可克隆整个用例及其关联录制

### 5. 发起回放

进入「回放中心」：

| 参数 | 说明 |
|------|------|
| 测试用例 | 选择要回放的用例 |
| 目标应用 | 选择回放打到哪个环境 |
| 并发数 | 同时发送的请求数，默认 1 |
| 请求间隔 | 每条请求之间的延迟（ms） |
| 忽略字段 | 对比时忽略的字段，点「推荐忽略字段」自动分析 |
| Webhook URL | 回放完成后的回调地址 |
| 通知类型 | 通用 JSON / 钉钉 / 企业微信 |

### 6. 定时回放

进入「定时回放」，创建定时任务：

- 支持标准 5 字段 Cron 表达式（`分 时 日 月 周`）
- 可选钉钉/企微 Webhook 通知
- 支持「立即执行」一次性触发

### 7. 查看结果

点击「查看结果」：

- **通过（PASS）**：diff_score = 0，响应与基线完全一致
- **失败（FAIL）**：diff_score > 0，有字段差异，可点击「查看 Diff」定位
- **错误（ERROR）**：网络错误或请求异常，查看 error_message
- 点击「导出 HTML 报告」可下载可离线查看的完整对比报告

---

## 前提：JVM-Sandbox Repeater 部署

目标服务器需要预先安装 JVM-Sandbox Repeater：

```bash
# 在目标服务器上执行
curl -s https://raw.githubusercontent.com/alibaba/jvm-sandbox-repeater/master/bin/bootstrap.sh | bash
```

或手动下载解压到 `/home/test/sandbox`（与应用配置中的 `sandbox_home` 一致）。

安装后目录结构：
```
/home/test/sandbox/              ← sandbox_home
/home/test/sandbox/sandbox-module/       ← 模块目录
    repeater-data/record/        ← 录制文件默认目录
```

---

## 目录结构

```
repeater-platform/
├── backend/
│   ├── main.py
│   ├── core/
│   │   └── scheduler.py         # APScheduler AsyncIOScheduler 单例
│   ├── models/                  # SQLAlchemy ORM 模型
│   │   ├── application.py
│   │   ├── recording.py
│   │   ├── test_case.py
│   │   ├── replay.py
│   │   └── schedule.py          # 定时回放任务模型
│   ├── schemas/                 # Pydantic 请求/响应 schema
│   ├── api/v1/                  # REST API 路由
│   │   ├── applications.py      # 应用管理（含完整级联删除）
│   │   ├── agents.py            # Agent 挂载/卸载
│   │   ├── sessions.py          # 录制会话 + 录制条目 + HAR 导入
│   │   ├── test_cases.py        # 测试用例管理（含克隆、忽略字段推荐）
│   │   ├── replays.py           # 回放任务 + 结果 + HTML 报告
│   │   ├── schedule.py          # 定时回放 CRUD + APScheduler 集成
│   │   ├── stats.py             # 趋势统计 + 每日任务查询
│   │   └── ci.py                # CI/CD 集成接口
│   ├── integration/
│   │   ├── ssh_executor.py      # Paramiko SSH/SFTP
│   │   ├── config_manager.py    # repeater-config.json 构建与推送
│   │   ├── repeater_client.py   # HTTP 调用 Repeater API
│   │   └── data_parser.py       # Hessian 2.0 解码 + 录制文件解析
│   └── utils/
│       └── diff.py              # deepdiff 响应对比
├── frontend/
│   └── src/
│       ├── views/
│       │   ├── dashboard/       # 数据总览（ECharts 趋势图，默认近 7 天）
│       │   ├── applications/    # 应用管理（含删除功能）
│       │   ├── recording/       # 录制中心（含 HAR 导入）
│       │   ├── testcases/       # 测试用例库（含 JSON 格式化编辑器）
│       │   ├── replay/          # 回放中心（含通知配置）
│       │   ├── results/         # 结果分析（含 HTML 报告导出）
│       │   └── schedule/        # 定时回放管理
│       ├── api/                 # Axios 接口封装
│       └── utils/time.ts        # UTC→本地时间格式化
└── demo-apps/                   # 示例被测应用（另见 /home/test 目录）
```

---

## 关键 API 端点

```
# 应用 & Agent
GET/POST /api/v1/applications
PUT      /api/v1/applications/{id}
DELETE   /api/v1/applications/{id}         # 级联删除全部关联数据
POST     /api/v1/applications/{id}/agent/attach
POST     /api/v1/applications/{id}/agent/detach

# 录制
POST   /api/v1/sessions                          开始录制会话
PUT    /api/v1/sessions/{id}/stop                停止录制
GET    /api/v1/recordings?path_contains=xxx      路径搜索
POST   /api/v1/recordings/import-har             HAR 文件导入
PATCH  /api/v1/recordings/{id}/tags              更新标签
PATCH  /api/v1/recordings/{id}/request           编辑请求体
DELETE /api/v1/recordings/batch                  批量删除

# 测试用例
GET/POST  /api/v1/test-cases
POST      /api/v1/test-cases/{id}/clone          克隆用例
GET       /api/v1/test-cases/{id}/suggest-ignore 推荐忽略字段

# 回放
POST /api/v1/replays                             发起回放（含 webhook_url / notify_type）
GET  /api/v1/replays/{job_id}/report             导出 HTML 报告

# 定时回放
GET/POST  /api/v1/schedules
PUT       /api/v1/schedules/{id}
POST      /api/v1/schedules/{id}/run-now         立即执行一次

# 统计
GET /api/v1/stats/trend?days=7&app_id=           每日趋势数据（默认近 7 天）
GET /api/v1/stats/summary?app_id=                整体汇总统计
GET /api/v1/stats/daily-jobs?date=2026-03-24     当日回放任务列表

# CI 集成
POST /api/v1/ci/replay                           触发回放并等待结果（同步）
```

---

## 常见问题

**录制数为 0 / 状态 DONE 但没有数据**
- 确认 Agent 状态为 ATTACHED（应用重启后需重新挂载！）
- 检查 sandbox 端口是否在监听：`ss -tlnp | grep 39393`
- 检查应用配置的「Repeater 端口」是否与实际应用端口一致

**挂载 Agent 报 AgentInitializationException**
- 最常见原因：`sandbox_port` 与其他应用冲突，每个应用必须使用不同端口
- 检查：`ss -tlnp | grep 3939`

**发现 PID 返回空**
- SSH 连通性或私钥路径配置错误（确认路径是平台机器上的绝对路径，如 `/home/test/.ssh/id_rsa`）
- SSH Host 字段不能有尾部空格

**回放全部失败（400 Bad Request）**
- 查看录制详情的「请求报文」，确认 `uri` 包含完整的查询参数

**diff_score 偏高（动态字段干扰）**
- 在回放中心使用「推荐忽略字段」按钮自动分析该用例的动态字段
- 或在「忽略字段」中手动添加 `timestamp`、`requestId` 等字段名
