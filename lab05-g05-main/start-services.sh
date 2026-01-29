#!/bin/bash

echo "==================================="
echo "Starting Lab05 Services"
echo "==================================="

# Start Docker services
echo "Step 1: Starting Docker infrastructure..."
docker compose up -d
sleep 15

# Create logs directory
mkdir -p logs

# Start Spring Boot services
echo "Step 2: Starting Spring Boot microservices..."

echo "Starting FileService (port 8082)..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
FILESERVICE_PID=$!
echo "FileService PID: $FILESERVICE_PID"
sleep 5

echo "Starting UserDetailService (port 8081)..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
USERDETAIL_PID=$!
echo "UserDetailService PID: $USERDETAIL_PID"
sleep 5

echo "Starting AIProcessingService (port 8083)..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
AIPROCESSING_PID=$!
echo "AIProcessingService PID: $AIPROCESSING_PID"
sleep 5

echo "Starting ApiGateway (port 8080)..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
GATEWAY_PID=$!
echo "ApiGateway PID: $GATEWAY_PID"

# Save PIDs
echo "$FILESERVICE_PID" > .pids
echo "$USERDETAIL_PID" >> .pids
echo "$AIPROCESSING_PID" >> .pids
echo "$GATEWAY_PID" >> .pids

echo ""
echo "==================================="
echo "Services Started!"
echo "==================================="
echo "PIDs saved to .pids file"
echo "Logs available in logs/ directory"
echo ""
echo "To view logs:"
echo "  tail -f logs/fileservice.log"
echo "  tail -f logs/aiprocessingservice.log"
echo ""

