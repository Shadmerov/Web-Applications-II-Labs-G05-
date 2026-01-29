#!/bin/bash

# Quick status check script for all services

echo "==================================="
echo "Lab05 Service Status"
echo "==================================="
echo ""

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

check_port() {
    local port=$1
    local name=$2
    if lsof -Pi :$port -sTCP:LISTEN -t >/dev/null 2>&1 ; then
        echo -e "$name (port $port): ${GREEN}RUNNING ✓${NC}"
    else
        echo -e "$name (port $port): ${RED}NOT RUNNING ✗${NC}"
    fi
}

# Check Docker services
echo "Infrastructure Services:"
echo "------------------------"
docker-compose ps 2>/dev/null || echo "Docker Compose not running"
echo ""

# Check Spring Boot services
echo "Spring Boot Services:"
echo "---------------------"
check_port 8081 "UserDetailService"
check_port 8082 "FileService"
check_port 8083 "AIProcessingService"
check_port 8080 "ApiGateway"
echo ""

# Check infrastructure ports
echo "Infrastructure Ports:"
echo "---------------------"
check_port 5432 "PostgreSQL"
check_port 9092 "Kafka"
check_port 9000 "MinIO API"
check_port 9001 "MinIO Console"
check_port 9090 "Keycloak"
echo ""

# Show recent log entries
echo "Recent Logs (last 5 lines):"
echo "---------------------------"
if [ -d logs ]; then
    for log in logs/*.log; do
        if [ -f "$log" ]; then
            echo ""
            echo "=== $(basename $log) ==="
            tail -5 "$log" 2>/dev/null
        fi
    done
else
    echo "No logs directory found"
fi

