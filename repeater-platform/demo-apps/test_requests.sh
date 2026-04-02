#!/bin/bash
# ─────────────────────────────────────────────────────────────
# 演示请求脚本 - 用于触发录制数据
# 在挂载 Agent、开启录制会话之后运行此脚本
# 脚本会向两个演示应用发送真实业务请求，产生可录制的流量
# ─────────────────────────────────────────────────────────────

ORDER_HOST="http://localhost:8081"
USER_HOST="http://localhost:8082"

GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

echo_step() {
    echo -e "${BLUE}>>> $1${NC}"
}

echo_ok() {
    echo -e "${GREEN}[OK]${NC} $1"
}

echo ""
echo -e "${YELLOW}======================================${NC}"
echo -e "${YELLOW}  演示应用请求脚本 - 录制回放平台测试${NC}"
echo -e "${YELLOW}======================================${NC}"
echo ""

# ── 检查服务是否启动 ──────────────────────────────────────────

check_service() {
    local url=$1
    local name=$2
    if curl -sf "$url" -o /dev/null 2>&1; then
        echo_ok "$name 可访问：$url"
    else
        echo -e "${YELLOW}[警告]${NC} $name 不可访问：$url（请确认服务已启动）"
    fi
}

echo_step "检查服务状态"
check_service "${ORDER_HOST}/api/orders" "订单服务"
check_service "${USER_HOST}/api/users" "用户服务"
echo ""

# ── 订单服务请求 ──────────────────────────────────────────────

echo_step "【订单服务】发送测试请求"
echo ""

echo "  1. 查询订单列表"
curl -s -X GET "${ORDER_HOST}/api/orders" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  2. 查询单个订单（orderId=1001）"
curl -s -X GET "${ORDER_HOST}/api/orders/1001" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  3. 创建新订单"
curl -s -X POST "${ORDER_HOST}/api/orders" \
  -H "Content-Type: application/json" \
  -d '{"userId":"user-001","productName":"KEYBOARD","quantity":1,"price":299.00}' \
  | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  4. 更新订单状态（orderId=1002 → PAID）"
curl -s -X PUT "${ORDER_HOST}/api/orders/1002/status" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID"}' | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  5. 查询按用户过滤的订单（userId=user-001）"
curl -s -X GET "${ORDER_HOST}/api/orders?userId=user-001" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  6. 查询订单统计"
curl -s -X GET "${ORDER_HOST}/api/orders/stats" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

# ── 用户服务请求 ──────────────────────────────────────────────

echo_step "【用户服务】发送测试请求"
echo ""

echo "  1. 查询用户列表"
curl -s -X GET "${USER_HOST}/api/users" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  2. 查询单个用户（id=101）"
curl -s -X GET "${USER_HOST}/api/users/101" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  3. 查询用户详情（含积分）"
curl -s -X GET "${USER_HOST}/api/users/102/profile" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  4. 注册新用户"
curl -s -X POST "${USER_HOST}/api/users" \
  -H "Content-Type: application/json" \
  -d '{"name":"赵六","email":"zhaoliu@example.com","phone":"13900004444"}' \
  | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  5. 更新用户等级（id=101 → VIP）"
curl -s -X PUT "${USER_HOST}/api/users/101" \
  -H "Content-Type: application/json" \
  -d '{"level":"VIP"}' | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

echo "  6. 查询 VIP 用户列表"
curl -s -X GET "${USER_HOST}/api/users?level=VIP" \
  -H "Accept: application/json" | python3 -m json.tool 2>/dev/null || echo "(curl 返回非 JSON)"
echo ""

# ── 完成 ──────────────────────────────────────────────────────

echo -e "${YELLOW}======================================${NC}"
echo -e "${GREEN}  请求发送完成！共 12 条请求${NC}"
echo ""
echo "  接下来在平台页面："
echo "  1. 点击「停止录制」触发数据拉取"
echo "  2. 进入「录制中心」查看录制条目"
echo "  3. 勾选录制 → 加入测试用例 → 回放"
echo -e "${YELLOW}======================================${NC}"
echo ""
