#!/bin/bash
# Start N-LSFT-PL2 (port 8081) and N-LSFT-VT (port 8082)
set -e

DEMO_DIR="$(cd "$(dirname "$0")" && pwd)"
PL2_JAR="$DEMO_DIR/n-lsft-pl2/target/n-lsft-pl2.jar"
VT_JAR="$DEMO_DIR/n-lsft-vt/target/n-lsft-vt.jar"

# Kill existing processes
fuser -k 8081/tcp 2>/dev/null && echo "Killed existing process on 8081" || true
fuser -k 8082/tcp 2>/dev/null && echo "Killed existing process on 8082" || true
sleep 1

# Start PL2
echo "Starting N-LSFT-PL2 on port 8081..."
nohup java -jar "$PL2_JAR" > /tmp/n-lsft-pl2.log 2>&1 &
PL2_PID=$!
echo "PL2 PID: $PL2_PID"

# Start VT
echo "Starting N-LSFT-VT on port 8082..."
nohup java -jar "$VT_JAR" > /tmp/n-lsft-vt.log 2>&1 &
VT_PID=$!
echo "VT PID: $VT_PID"

# Wait for startup
echo "Waiting for services to start..."
sleep 15

# Health check
echo ""
echo "=== Health Check ==="
PL2_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8081/api/customers/stats)
VT_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8082/api/customers/stats)
echo "PL2 (8081): HTTP $PL2_STATUS"
echo "VT  (8082): HTTP $VT_STATUS"

if [ "$PL2_STATUS" = "200" ] && [ "$VT_STATUS" = "200" ]; then
    echo ""
    echo "✅ Both services are running."
    echo "   PL2 log: /tmp/n-lsft-pl2.log"
    echo "   VT  log: /tmp/n-lsft-vt.log"
    echo ""
    echo "Run tests: bash $DEMO_DIR/test-lsft.sh"
else
    echo "❌ Startup failed. Check logs: /tmp/n-lsft-pl2.log  /tmp/n-lsft-vt.log"
    exit 1
fi
