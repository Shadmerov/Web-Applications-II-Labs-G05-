#!/bin/bash

echo "🚀 Starting all services with AI configuration..."

# Stop any existing services
pkill -f "gradle.*bootRun" 2>/dev/null || true
sleep 3

# Set AI environment variables
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL="llama-3.3-70b-versatile"

mkdir -p logs

# Start services
echo "Starting FileService..."
nohup ./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
FILE_PID=$!
sleep 10

echo "Starting UserDetailService..."
nohup ./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
USER_PID=$!
sleep 10

echo "Starting AIProcessingService..."
nohup ./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
AI_PID=$!
sleep 12

echo "Starting ApiGateway..."
nohup ./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
GATEWAY_PID=$!
sleep 10

echo ""
echo "✅ Services started!"
echo "FileService: $FILE_PID"
echo "UserDetailService: $USER_PID"
echo "AIProcessingService: $AI_PID"
echo "ApiGateway: $GATEWAY_PID"
echo ""
echo "Checking ports..."
lsof -i :8080 -i :8081 -i :8082 -i :8083 | grep LISTEN || echo "Still starting..."
echo ""
echo "Access: http://localhost:8080"
echo "Logs: tail -f logs/*.log"

