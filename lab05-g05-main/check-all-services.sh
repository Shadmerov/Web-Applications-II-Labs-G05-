#!/bin/bash

echo "========================================="
echo "Complete System Status Check"
echo "========================================="
echo ""

# Check Docker
echo "1. Docker Services:"
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}" 2>/dev/null || echo "Docker not available"
echo ""

# Check Spring Boot processes
echo "2. Spring Boot Services (Java processes):"
ps aux | grep -E "gradle.*bootRun|java.*spring" | grep -v grep | awk '{print $2, $11, $12, $13}' || echo "No Spring Boot services running"
echo ""

# Check listening ports
echo "3. Listening Ports:"
lsof -iTCP -sTCP:LISTEN -P | grep -E ":(5432|8080|8081|8082|8083|9000|9090|9092)" | awk '{print $1, $9}' | sort -u || echo "No ports listening"
echo ""

# Test HTTP endpoints
echo "4. HTTP Health Checks:"
for port in 8080 8081 8082 8083; do
    if curl -s -m 2 http://localhost:$port/actuator/health > /dev/null 2>&1; then
        echo "  ✅ Port $port - Service responding"
    else
        echo "  ❌ Port $port - No response"
    fi
done
echo ""

# Check log files
echo "5. Log Files Status:"
if [ -d logs ]; then
    ls -lh logs/*.log 2>/dev/null | awk '{print "  ", $9, "-", $5}' || echo "  No log files"
else
    echo "  logs directory does not exist"
fi
echo ""

# Check database
echo "6. Database Check:"
docker exec lab05-postgres psql -U postgres -c "SELECT count(*) as total_databases FROM pg_database WHERE datistemplate = false;" 2>/dev/null || echo "Cannot connect to database"
echo ""

echo "========================================="
echo "Status check complete"
echo "========================================="

