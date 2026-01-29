#!/bin/bash
# Comprehensive System Status Check

echo "======================================"
echo "Lab05 System Health Check"
echo "======================================"
echo ""

# Check Docker containers
echo "1. Docker Services Status:"
echo "--------------------------"
docker ps --format "{{.Names}}: {{.Status}}" 2>/dev/null | grep lab05 || echo "No lab05 containers running"
echo ""

# Check Spring Boot services
echo "2. Spring Boot Services:"
echo "------------------------"
for port in 8080 8081 8082 8083; do
    if nc -z localhost $port 2>/dev/null; then
        echo "Port $port: ✓ RUNNING"
    else
        echo "Port $port: ✗ NOT RUNNING"
    fi
done
echo ""

# Check Frontend
echo "3. Frontend Service:"
echo "--------------------"
if nc -z localhost 5173 2>/dev/null; then
    echo "Port 5173: ✓ RUNNING"
else
    echo "Port 5173: ✗ NOT RUNNING"
fi
echo ""

# Check infrastructure ports
echo "4. Infrastructure Services:"
echo "---------------------------"
echo -n "PostgreSQL (5432): "
nc -z localhost 5432 2>/dev/null && echo "✓" || echo "✗"
echo -n "Kafka (9092): "
nc -z localhost 9092 2>/dev/null && echo "✓" || echo "✗"
echo -n "MinIO API (9000): "
nc -z localhost 9000 2>/dev/null && echo "✓" || echo "✗"
echo -n "MinIO Console (9001): "
nc -z localhost 9001 2>/dev/null && echo "✓" || echo "✗"
echo -n "Keycloak (9090): "
nc -z localhost 9090 2>/dev/null && echo "✓" || echo "✗"
echo ""

# Check logs
echo "5. Recent Service Activity:"
echo "---------------------------"
if [ -d logs ]; then
    for log in logs/*.log; do
        if [ -f "$log" ]; then
            echo "$(basename $log): $(wc -l < "$log") lines"
        fi
    done
else
    echo "No logs directory"
fi
echo ""

# Check frontend node_modules
echo "6. Frontend Dependencies:"
echo "-------------------------"
if [ -d FilePortalFrontend/node_modules ]; then
    echo "✓ node_modules installed"
else
    echo "✗ node_modules missing - run: cd FilePortalFrontend && npm install"
fi
echo ""

echo "======================================"
echo "Summary"
echo "======================================"
echo "Run './start-app.sh' to start all services"
echo "Run 'cd FilePortalFrontend && npm run dev' to start frontend"
echo ""

