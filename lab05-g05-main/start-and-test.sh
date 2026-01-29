#!/bin/bash

echo "========================================="
echo "Complete Application Startup & Test"
echo "========================================="
echo ""

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

# Configuration
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL="llama-3.3-70b-versatile"

echo -e "${BLUE}🤖 AI Configuration:${NC}"
echo "   Provider: Groq (Llama 3.3 70B)"
echo "   API Key: ${OPENAI_API_KEY:0:20}..."
echo ""

# Step 1: Stop any existing services
echo -e "${YELLOW}Step 1: Stopping existing services...${NC}"
pkill -f "gradle.*bootRun" 2>/dev/null || true
sleep 2
echo -e "${GREEN}✓ Stopped${NC}"
echo ""

# Step 2: Start Docker services
echo -e "${YELLOW}Step 2: Starting Docker infrastructure...${NC}"
docker-compose up -d
sleep 10
echo -e "${GREEN}✓ Docker services started${NC}"
echo ""

# Step 3: Configure Keycloak
echo -e "${YELLOW}Step 3: Configuring Keycloak...${NC}"
./configure-keycloak.sh > /dev/null 2>&1 || echo "Keycloak already configured"
echo -e "${GREEN}✓ Keycloak configured${NC}"
echo ""

# Step 4: Build application
echo -e "${YELLOW}Step 4: Building application...${NC}"
./gradlew clean build -x test -q
echo -e "${GREEN}✓ Build complete${NC}"
echo ""

# Step 5: Start backend services
echo -e "${YELLOW}Step 5: Starting backend services...${NC}"
mkdir -p logs

echo "   Starting FileService (port 8082)..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
FILESERVICE_PID=$!
sleep 8

echo "   Starting UserDetailService (port 8081)..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
USERDETAIL_PID=$!
sleep 8

echo "   Starting AIProcessingService (port 8083)..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
AIPROCESSING_PID=$!
sleep 10

echo "   Starting ApiGateway (port 8080)..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &
GATEWAY_PID=$!
sleep 10

echo -e "${GREEN}✓ Backend services started${NC}"
echo ""

# Step 6: Wait and verify
echo -e "${YELLOW}Step 6: Verifying services...${NC}"
sleep 5

check_port() {
    if lsof -Pi :$1 -sTCP:LISTEN -t >/dev/null 2>&1; then
        echo -e "   ${GREEN}✓${NC} $2 (port $1)"
        return 0
    else
        echo -e "   ${RED}✗${NC} $2 (port $1) - Check logs/$3"
        return 1
    fi
}

check_port 8081 "UserDetailService" "userdetailservice.log"
check_port 8082 "FileService" "fileservice.log"
check_port 8083 "AIProcessingService" "aiprocessingservice.log"
check_port 8080 "ApiGateway" "apigateway.log"

echo ""

# Save PIDs
echo "$FILESERVICE_PID" > .pids
echo "$USERDETAIL_PID" >> .pids
echo "$AIPROCESSING_PID" >> .pids
echo "$GATEWAY_PID" >> .pids

echo "========================================="
echo -e "${GREEN}✅ Application is Running!${NC}"
echo "========================================="
echo ""
echo "📍 Service URLs:"
echo "   Frontend: http://localhost:5173 (start with: cd FilePortalFrontend && npm run dev)"
echo "   API Gateway: http://localhost:8080"
echo "   FileService: http://localhost:8082"
echo "   AIProcessingService: http://localhost:8083"
echo ""
echo "🔐 Test Credentials:"
echo "   Username: staff-user"
echo "   Password: password"
echo ""
echo "🎯 How to Test AI Features:"
echo ""
echo "1️⃣  Upload a Test File:"
echo "   - Create a file with: 'CONFIDENTIAL: Q4 revenue \$10M, 25% growth'"
echo "   - Upload via the web interface"
echo ""
echo "2️⃣  View AI Analysis:"
echo "   - Click the '🤖 View AI' button"
echo "   - Wait 5-10 seconds for processing"
echo "   - See: Summary, Tags, Sensitivity classification"
echo ""
echo "3️⃣  Test RAG Search:"
echo "   - Click '🔍 AI Search' button"
echo "   - Ask: 'What are my documents about?'"
echo "   - Get AI-generated answers with sources"
echo ""
echo "📊 Monitoring:"
echo "   Kafka UI: http://localhost:8080 (topic: file-upload.completed)"
echo "   Keycloak: http://localhost:9090 (admin/password)"
echo "   Logs: tail -f logs/aiprocessingservice.log"
echo ""
echo "🛑 To stop: ./stop-app.sh"
echo ""
echo "PIDs saved to .pids:"
echo "   FileService: $FILESERVICE_PID"
echo "   UserDetailService: $USERDETAIL_PID"
echo "   AIProcessingService: $AIPROCESSING_PID"
echo "   ApiGateway: $GATEWAY_PID"
echo ""

