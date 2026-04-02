#!/bin/bash

echo "=== 启动电商系统所有服务 ==="
echo "开始启动时间: $(date)"
echo ""

# 检查 Java 是否可用
if ! command -v java &> /dev/null; then
    echo "错误: Java 未找到"
    exit 1
fi

echo "Java 版本:"
java -version
echo ""

# 服务配置
SERVICES=(
  "demo-order-service:8093"
  "demo-user-service:8094"
  "product-service:8087"
  "payment-service:8090"
  "inventory-service:8091"
  "shipping-service:8092"
)

# 启动所有服务
echo "启动所有服务..."
for service in "${SERVICES[@]}"; do
  service_name=$(echo $service | cut -d: -f1)
  port=$(echo $service | cut -d: -f2)
  echo "启动 $service_name (端口: $port)..."
  if [[ "$service_name" == "demo-order-service" || "$service_name" == "demo-user-service" ]]; then
    java -jar "$service_name/target/$service_name.jar" > "$service_name.log" 2>&1 &
else
    java -jar "$service_name/target/demo-$service_name.jar" > "$service_name.log" 2>&1 &
fi
  sleep 3
done

# 检查服务状态
echo ""
echo "检查服务状态..."
for service in "${SERVICES[@]}"; do
  service_name=$(echo $service | cut -d: -f1)
  port=$(echo $service | cut -d: -f2)
  echo -n "$service_name (端口: $port): "
  curl -s "http://localhost:$port/api/health" > /dev/null && echo "✅ 运行中" || echo "❌ 未启动"
done

echo ""
echo "=== 服务启动完成 ==="
echo "结束启动时间: $(date)"
