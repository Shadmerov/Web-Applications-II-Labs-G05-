#!/bin/bash

echo "=========================================="
echo "Lab05 Comprehensive System Check"
echo "=========================================="
echo ""

# Check Docker
echo "1. Docker Status:"
if command -v docker &> /dev/null; then
    if docker info &> /dev/null; then
        echo "   ✓ Docker is running"
        docker ps --format "   - {{.Names}}: {{.Status}}" 2>/dev/null
    else
        echo "   ✗ Docker daemon is not running"
    fi
else
    echo "   ✗ Docker is not installed"
fi
echo ""

# Check Java processes
echo "2. Java Services (PIDs):"
ps aux | grep -E "bootRun|java.*lab05" | grep -v grep | awk '{print "   - PID " $2 ": " $11 " " $12 " " $13}' || echo "   No Java services running"
echo ""

# Check ports
echo "3. Ports in use:"
netstat -an 2>/dev/null | grep LISTEN | grep -E '(8080|8081|8082|8083|5432|9092|9000|9001|9090|5173)' | awk '{print "   - " $4}' || echo "   No services detected on expected ports"
echo ""

# Check recent log timestamps
echo "4. Recent Activity (log timestamps):"
for log in logs/*.log; do
    if [ -f "$log" ]; then
        last_line=$(tail -1 "$log" 2>/dev/null)
        echo "   - $(basename $log): $last_line" | head -c 100
        echo ""
    fi
done
echo ""

# Check if .pids file exists
echo "5. Process IDs file:"
if [ -f .pids ]; then
    echo "   Content of .pids:"
    cat .pids | sed 's/^/   /'
else
    echo "   No .pids file found"
fi
echo ""

# Summary
echo "=========================================="
echo "Summary:"
echo "=========================================="
echo "Run './start-app.sh' to start all services"
echo "Run './stop-app.sh' to stop all services"
echo "Run './verify-system.sh' for detailed checks"
echo ""

