#!/bin/bash

# 集成测试脚本 - 测试电商系统完整流程

echo "=== 电商系统集成测试 ==="
echo "开始测试时间: $(date)"
echo ""

# 测试环境配置
BASE_URL="http://localhost"
ORDER_SERVICE_PORT=8093
USER_SERVICE_PORT=8094
PRODUCT_SERVICE_PORT=8087
PAYMENT_SERVICE_PORT=8090
INVENTORY_SERVICE_PORT=8091
SHIPPING_SERVICE_PORT=8092

# 测试步骤1: 查询商品列表
echo "1. 查询商品列表"
curl -s "${BASE_URL}:${PRODUCT_SERVICE_PORT}/api/products" | jq

# 测试步骤2: 创建订单
echo ""
echo "2. 创建订单"
ORDER_RESPONSE=$(curl -s -X POST "${BASE_URL}:${ORDER_SERVICE_PORT}/api/orders" \
  -H "Content-Type: application/json" \
  -d '{"userId": "user-001", "productId": "P001", "productName": "Laptop Pro", "quantity": 1, "price": 9999.99}')

echo "订单创建响应:"
echo "$ORDER_RESPONSE" | jq

# 提取订单ID
ORDER_ID=$(echo "$ORDER_RESPONSE" | jq -r '.data.orderId')
echo "创建的订单ID: $ORDER_ID"

# 测试步骤3: 查询订单详情
echo ""
echo "3. 查询订单详情"
curl -s "${BASE_URL}:${ORDER_SERVICE_PORT}/api/orders/$ORDER_ID" | jq

# 测试步骤4: 更新订单状态为已支付
echo ""
echo "4. 更新订单状态为已支付"
PAYMENT_RESPONSE=$(curl -s -X PUT "${BASE_URL}:${ORDER_SERVICE_PORT}/api/orders/$ORDER_ID/status" \
  -H "Content-Type: application/json" \
  -d '{"status": "PAID"}')

echo "支付响应:"
echo "$PAYMENT_RESPONSE" | jq

# 测试步骤5: 查询支付详情
echo ""
echo "5. 查询支付详情"
PAYMENT_ID=$(echo "$PAYMENT_RESPONSE" | jq -r '.data.paymentId')
if [ "$PAYMENT_ID" != "null" ]; then
  curl -s "${BASE_URL}:${PAYMENT_SERVICE_PORT}/api/payments/$PAYMENT_ID" | jq
else
  echo "支付ID获取失败"
fi

# 测试步骤6: 更新订单状态为已发货
echo ""
echo "6. 更新订单状态为已发货"
SHIPPING_RESPONSE=$(curl -s -X PUT "${BASE_URL}:${ORDER_SERVICE_PORT}/api/orders/$ORDER_ID/status" \
  -H "Content-Type: application/json" \
  -d '{"status": "SHIPPED"}')

echo "发货响应:"
echo "$SHIPPING_RESPONSE" | jq

# 测试步骤7: 查询物流详情
echo ""
echo "7. 查询物流详情"
SHIPMENT_ID=$(echo "$SHIPPING_RESPONSE" | jq -r '.data.shipmentId')
if [ "$SHIPMENT_ID" != "null" ]; then
  curl -s "${BASE_URL}:${SHIPPING_SERVICE_PORT}/api/shipping/$SHIPMENT_ID" | jq
else
  echo "物流ID获取失败"
fi

# 测试步骤8: 获取用户详情（包含订单和支付信息）
echo ""
echo "8. 获取用户详情"
curl -s "${BASE_URL}:${USER_SERVICE_PORT}/api/users/101/profile" | jq

# 测试步骤9: 获取系统统计信息
echo ""
echo "9. 获取订单统计"
curl -s "${BASE_URL}:${ORDER_SERVICE_PORT}/api/orders/stats" | jq

echo ""
echo "10. 获取支付统计"
curl -s "${BASE_URL}:${PAYMENT_SERVICE_PORT}/api/payments/stats" | jq

echo ""
echo "11. 获取库存统计"
curl -s "${BASE_URL}:${INVENTORY_SERVICE_PORT}/api/inventory/stats" | jq

echo ""
echo "12. 获取物流统计"
curl -s "${BASE_URL}:${SHIPPING_SERVICE_PORT}/api/shipping/stats" | jq

echo ""
echo "=== 集成测试完成 ==="
echo "结束测试时间: $(date)"
