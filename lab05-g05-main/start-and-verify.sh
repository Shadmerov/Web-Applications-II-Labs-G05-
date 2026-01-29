#!/bin/bash

# Complete startup and verification script
set -e

echo "======================================"
echo "Lab05 Complete Startup & Verification"
echo "======================================"
echo ""

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Set environment variables
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_API_KEY="$OPENAI_API_KEY"

echo "Environment configured:"
echo "  API Key: ${OPENAI_API_KEY:0:15}..."
echo "  Base URL: $SPRING_AI_OPENAI_BASE_URL"
echo ""

# Step 1: Check Docker
echo "Step 1: Checking Docker..."
if docker info > /dev/null 2>&1; then
    echo -e "${GREEN}✓ Docker is running${NC}"
else
    echo -e "${RED}✗ Docker is not running${NC}"
    echo "Please start Docker Desktop and run this script again."
    exit 1
fi
echo ""

# Step 2: Start Docker services
echo "Step 2: Starting Docker infrastructure..."
docker-compose up -d
echo ""

# Step 3: Wait for services
echo "Step 3: Waiting for infrastructure services..."
echo -n "Waiting for PostgreSQL (30s)..."
sleep 10
echo -n "."
sleep 10
echo -n "."
sleep 10
echo -e " ${GREEN}✓${NC}"

echo -n "Waiting for Kafka (30s)..."
sleep 10
echo -n "."
sleep 10
echo -n "."
sleep 10
echo -e " ${GREEN}✓${NC}"

echo -n "Waiting for Keycloak (30s)..."
sleep 10
echo -n "."
sleep 10
echo -n "."
sleep 10
echo -e " ${GREEN}✓${NC}"
echo ""

# Step 4: Verify Docker services
echo "Step 4: Verifying Docker services..."
docker ps --format "  - {{.Names}}: {{.Status}}"
echo ""

# Step 5: Build Spring Boot applications
echo "Step 5: Building Spring Boot applications..."
./gradlew clean build -x test
echo -e "${GREEN}✓ Build completed${NC}"
echo ""

# Step 6: Start Spring Boot services
echo "Step 6: Starting Spring Boot microservices..."
mkdir -p logs

echo "  Starting UserDetailService (port 8081)..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
USERDETAIL_PID=$!
sleep 10

echo "  Starting FileService (port 8082)..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
FILESERVICE_PID=$!
sleep 10

echo "  Starting AIProcessingService (port 8083)..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
AIPROCESSING_PID=$!
sleep 10

echo "  Starting ApiGateway (port 8080)..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
GATEWAY_PID=$!
sleep 20

echo ""

# Save PIDs
echo "$USERDETAIL_PID" > .pids
echo "$FILESERVICE_PID" >> .pids
echo "$AIPROCESSING_PID" >> .pids
echo "$GATEWAY_PID" >> .pids

# Step 7: Verify services
echo "Step 7: Verifying all services..."
echo ""

check_service() {
    local port=$1
    local name=$2
    if lsof -i :$port > /dev/null 2>&1; then
        echo -e "  ${GREEN}✓${NC} $name (port $port) is RUNNING"
        return 0
    else
        echo -e "  ${RED}✗${NC} $name (port $port) is NOT RUNNING"
        return 1
    fi
}

# Check all services
ALL_OK=true

if ! check_service 5432 "PostgreSQL"; then ALL_OK=false; fi
if ! check_service 9092 "Kafka"; then ALL_OK=false; fi
if ! check_service 9000 "MinIO"; then ALL_OK=false; fi
if ! check_service 9090 "Keycloak"; then ALL_OK=false; fi
if ! check_service 8081 "UserDetailService"; then ALL_OK=false; fi
if ! check_service 8082 "FileService"; then ALL_OK=false; fi
if ! check_service 8083 "AIProcessingService"; then ALL_OK=false; fi
if ! check_service 8080 "ApiGateway"; then ALL_OK=false; fi

echo ""

if [ "$ALL_OK" = true ]; then
    echo "======================================"
    echo -e "${GREEN}✓ ALL SERVICES RUNNING SUCCESSFULLY!${NC}"
    echo "======================================"
else
    echo "======================================"
    echo -e "${YELLOW}⚠ Some services failed to start${NC}"
    echo "======================================"
    echo "Check logs:"
    echo "  tail -f logs/userdetailservice.log"
    echo "  tail -f logs/fileservice.log"
    echo "  tail -f logs/aiprocessingservice.log"
    echo "  tail -f logs/apigateway.log"
fi

echo ""
echo "Service URLs:"
echo "  - API Gateway:    http://localhost:8080"
echo "  - MinIO Console:  http://localhost:9001 (admin/admin123)"
echo "  - Keycloak:       http://localhost:9090 (admin/admin)"
echo "  - Kafka UI:       http://localhost:8080"
echo ""
echo "To stop services: ./stop-app.sh"
echo "To view logs: tail -f logs/*.log"
echo ""

