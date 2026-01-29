#!/bin/bash

# Lab05 Application Startup Script
# This script starts all necessary services for the file management system

set -e  # Exit on error

echo "==================================="
echo "Lab05 Application Startup"
echo "==================================="
echo ""

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Function to check if a port is in use
check_port() {
    local port=$1
    if lsof -Pi :$port -sTCP:LISTEN -t >/dev/null 2>&1 ; then
        return 0
    else
        return 1
    fi
}

# Function to wait for a port to be available
wait_for_port() {
    local port=$1
    local service=$2
    local max_wait=60
    local elapsed=0

    echo -n "Waiting for $service (port $port) to be ready..."
    while ! check_port $port && [ $elapsed -lt $max_wait ]; do
        sleep 2
        elapsed=$((elapsed + 2))
        echo -n "."
    done

    if check_port $port; then
        echo -e " ${GREEN}✓${NC}"
        return 0
    else
        echo -e " ${RED}✗${NC}"
        return 1
    fi
}

# Step 1: Check Docker
echo "Step 1: Checking Docker..."
if ! docker info > /dev/null 2>&1; then
    echo -e "${RED}Docker is not running!${NC}"
    echo "Please start Docker Desktop and run this script again."
    exit 1
fi
echo -e "${GREEN}Docker is running ✓${NC}"
echo ""

# Step 2: Start infrastructure services
echo "Step 2: Starting infrastructure services (PostgreSQL, Kafka, MinIO, Keycloak)..."
docker-compose up -d

# Wait for critical services
echo ""
echo "Waiting for infrastructure services to be ready..."
wait_for_port 5432 "PostgreSQL" || { echo -e "${RED}PostgreSQL failed to start${NC}"; exit 1; }
wait_for_port 9092 "Kafka" || { echo -e "${RED}Kafka failed to start${NC}"; exit 1; }
wait_for_port 9000 "MinIO" || { echo -e "${RED}MinIO failed to start${NC}"; exit 1; }
wait_for_port 9090 "Keycloak" || { echo -e "${YELLOW}Keycloak may take longer to start...${NC}"; }

echo ""
echo -e "${GREEN}Infrastructure services are ready!${NC}"
echo ""

# Step 3: Build Spring Boot applications
echo "Step 3: Building Spring Boot applications..."
./gradlew clean build -x test || { echo -e "${RED}Build failed${NC}"; exit 1; }
echo -e "${GREEN}Build completed ✓${NC}"
echo ""

# Step 4: Check for API keys
echo "Step 4: Checking configuration..."
if [ -z "$OPENAI_API_KEY" ]; then
    echo -e "${YELLOW}Warning: OPENAI_API_KEY not set!${NC}"
    echo "AI Processing Service will not work without an API key."
    echo "Set it with: export OPENAI_API_KEY='your-key'"
    echo ""
    read -p "Continue anyway? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# Step 5: Start Spring Boot services
echo ""
echo "Step 5: Starting Spring Boot microservices..."
echo ""

# Create logs directory
mkdir -p logs

# Start FileService
echo "Starting FileService (port 8082)..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
FILESERVICE_PID=$!
echo "FileService PID: $FILESERVICE_PID"

# Wait a bit before starting next service
sleep 5

# Start UserDetailService
echo "Starting UserDetailService (port 8081)..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
USERDETAIL_PID=$!
echo "UserDetailService PID: $USERDETAIL_PID"

sleep 5

# Start AIProcessingService
echo "Starting AIProcessingService (port 8083)..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
AIPROCESSING_PID=$!
echo "AIProcessingService PID: $AIPROCESSING_PID"

sleep 5

# Start ApiGateway
echo "Starting ApiGateway (port 8080)..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
GATEWAY_PID=$!
echo "ApiGateway PID: $GATEWAY_PID"

echo ""
echo "Waiting for services to start..."
sleep 15

# Check if services are running
echo ""
echo "==================================="
echo "Service Status Check"
echo "==================================="

check_port 8081 && echo -e "UserDetailService (8081): ${GREEN}RUNNING ✓${NC}" || echo -e "UserDetailService (8081): ${RED}NOT RUNNING ✗${NC}"
check_port 8082 && echo -e "FileService (8082): ${GREEN}RUNNING ✓${NC}" || echo -e "FileService (8082): ${RED}NOT RUNNING ✗${NC}"
check_port 8083 && echo -e "AIProcessingService (8083): ${GREEN}RUNNING ✓${NC}" || echo -e "AIProcessingService (8083): ${RED}NOT RUNNING ✗${NC}"
check_port 8080 && echo -e "ApiGateway (8080): ${GREEN}RUNNING ✓${NC}" || echo -e "ApiGateway (8080): ${YELLOW}STARTING...${NC}"

echo ""
echo "==================================="
echo "Infrastructure Services"
echo "==================================="
echo "PostgreSQL:  http://localhost:5432"
echo "MinIO:       http://localhost:9000 (Console: http://localhost:9001)"
echo "Keycloak:    http://localhost:9090"
echo "Kafka:       localhost:9092"
echo "Kafka UI:    http://localhost:8080 (if available)"
echo ""

echo "==================================="
echo "Application URLs"
echo "==================================="
echo "UserDetailService: http://localhost:8081"
echo "FileService:       http://localhost:8082"
echo "AIProcessingService: http://localhost:8083"
echo "ApiGateway:        http://localhost:8080"
echo ""

echo "==================================="
echo "Logs Location"
echo "==================================="
echo "FileService:        logs/fileservice.log"
echo "UserDetailService:  logs/userdetailservice.log"
echo "AIProcessingService: logs/aiprocessingservice.log"
echo "ApiGateway:         logs/apigateway.log"
echo ""

echo "==================================="
echo "Service PIDs (for stopping)"
echo "==================================="
echo "FileService: $FILESERVICE_PID"
echo "UserDetailService: $USERDETAIL_PID"
echo "AIProcessingService: $AIPROCESSING_PID"
echo "ApiGateway: $GATEWAY_PID"
echo ""
echo "To stop all services, run: ./stop-app.sh"
echo ""

# Save PIDs for stop script
echo "$FILESERVICE_PID" > .pids
echo "$USERDETAIL_PID" >> .pids
echo "$AIPROCESSING_PID" >> .pids
echo "$GATEWAY_PID" >> .pids

echo -e "${GREEN}Application startup complete!${NC}"
echo ""
echo "Next steps:"
echo "1. Configure Keycloak (see KEYCLOAK_AI_SETUP.md)"
echo "2. Set OPENAI_API_KEY if not already set"
echo "3. Access the API Gateway at http://localhost:8080"
echo ""
echo "To view logs in real-time:"
echo "  tail -f logs/fileservice.log"
echo "  tail -f logs/aiprocessingservice.log"

