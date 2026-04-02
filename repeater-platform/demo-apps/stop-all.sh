#!/bin/bash

# 停止所有服务的脚本

echo "=== 停止电商系统所有服务 ==="
echo "开始停止时间: $(date)"
echo ""

# 服务配置
SERVICES=(
  "demo-order-service"
  "demo-user-service"
  "product-service"
  "payment-service"
  "inventory-service"
  "shipping-service"
)

# 停止所有服务
echo "停止所有服务..."
for service in "${SERVICES[@]}"; do
  echo -n "停止 $service... "
  # 查找并停止服务进程
  PID=$(ps aux | grep "$service.jar" | grep -v grep | awk '{print $2}')
  if [ ! -z "$PID" ]; then
    kill $PID
    echo "✅ 已停止 (PID: $PID)"
  else
    echo "❌ 未运行"
  fi
done

# 清理日志文件
echo ""
echo "清理日志文件..."
for service in "${SERVICES[@]}"; do
  if [ -f "$service.log" ]; then
    rm "$service.log"
    echo "已清理 $service.log"
  fi
done

echo ""
echo "=== 服务停止完成 ==="
echo "结束停止时间: $(date)"
