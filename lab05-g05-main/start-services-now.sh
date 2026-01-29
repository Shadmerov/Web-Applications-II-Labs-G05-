#!/bin/bash

export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_API_KEY="$OPENAI_API_KEY"

cd /Users/shadmehrrahmati/Downloads/lab05-g05
mkdir -p logs

echo "Starting Spring Boot Services..."
echo "Environment: API Key configured"
echo ""

echo "[1/4] Starting UserDetailService (8081)..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
echo "      PID: $!"
sleep 10

echo "[2/4] Starting FileService (8082)..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
echo "      PID: $!"
sleep 10

echo "[3/4] Starting AIProcessingService (8083)..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
echo "      PID: $!"
sleep 10

echo "[4/4] Starting ApiGateway (8080)..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
echo "      PID: $!"

echo ""
echo "Waiting for services to start (30 seconds)..."
sleep 30

echo ""
echo "Checking service status..."
lsof -i :8081 > /dev/null 2>&1 && echo "✓ UserDetailService (8081) - Running" || echo "✗ UserDetailService (8081) - Not Running"
lsof -i :8082 > /dev/null 2>&1 && echo "✓ FileService (8082) - Running" || echo "✗ FileService (8082) - Not Running"
lsof -i :8083 > /dev/null 2>&1 && echo "✓ AIProcessingService (8083) - Running" || echo "✗ AIProcessingService (8083) - Not Running"
lsof -i :8080 > /dev/null 2>&1 && echo "✓ ApiGateway (8080) - Running" || echo "✗ ApiGateway (8080) - Not Running"

echo ""
echo "View logs: tail -f logs/*.log"
echo "Stop services: ./stop-app.sh"

