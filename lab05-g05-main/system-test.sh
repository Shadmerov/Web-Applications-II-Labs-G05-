#!/bin/bash

echo "======================================="
echo "Lab05 System Test Report"
echo "======================================="
echo ""

# Test Docker services
echo "1. Docker Services Status:"
echo "-------------------------"
docker ps --format "table {{.Names}}\t{{.Status}}" 2>/dev/null || echo "Docker not accessible"
echo ""

# Test ports
echo "2. Port Availability:"
echo "-------------------------"
for port in 5432 9000 9090 8080 8081 8082 8083; do
    if lsof -i :$port > /dev/null 2>&1; then
        echo "✓ Port $port is LISTENING"
    else
        echo "✗ Port $port is NOT listening"
    fi
done
echo ""

# Test HTTP endpoints
echo "3. HTTP Endpoints:"
echo "-------------------------"
for url in "http://localhost:9090" "http://localhost:9001" "http://localhost:8082/actuator/health" "http://localhost:8081/actuator/health" "http://localhost:8083/actuator/health"; do
    if curl -s -o /dev/null -w "%{http_code}" "$url" --max-time 2 | grep -q "200\|302"; then
        echo "✓ $url is responding"
    else
        echo "✗ $url is not responding"
    fi
done
echo ""

# Check log files
echo "4. Log Files:"
echo "-------------------------"
if [ -d "logs" ]; then
    ls -lh logs/*.log 2>/dev/null | awk '{print $9, "-", $5}' || echo "No log files found"
else
    echo "logs directory not found"
fi
echo ""

# Check for running Java processes
echo "5. Java Processes:"
echo "-------------------------"
ps aux | grep java | grep -E "FileService|UserDetail|AIProcessing|ApiGateway" | grep -v grep | wc -l | xargs echo "Running Java services:"
echo ""

echo "======================================="
echo "Test Complete"
echo "======================================="

