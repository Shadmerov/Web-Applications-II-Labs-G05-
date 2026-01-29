#!/bin/bash
# Simple one-command startup for Lab05 with Groq

# Set Groq API configuration
# Set your Groq API key: export OPENAI_API_KEY="gsk_..." or add it below
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL="llama-3.3-70b-versatile"

echo "======================================"
echo "🚀 Starting Lab05 with Groq AI"
echo "======================================"
echo ""
echo "✅ API Key configured"
echo "✅ Using Groq endpoint: api.groq.com"
echo "✅ Model: llama-3.3-70b-versatile"
echo ""

# Start Docker services
echo "📦 Starting Docker services..."
docker-compose up -d

echo ""
echo "⏳ Waiting for services to be ready (90 seconds)..."
echo "  This includes PostgreSQL, Kafka, MinIO, and Keycloak..."
sleep 90

echo ""
echo "🔨 Building Spring Boot applications..."
./gradlew clean build -x test

echo ""
echo "🚀 Starting microservices in background..."
mkdir -p logs

echo "  Starting FileService..."
./gradlew :FileService:bootRun > logs/fileservice.log 2>&1 &
sleep 8

echo "  Starting UserDetailService..."
./gradlew :UserDetailService:bootRun > logs/userdetailservice.log 2>&1 &
sleep 8

echo "  Starting AIProcessingService..."
./gradlew :AIProcessingService:bootRun > logs/aiprocessingservice.log 2>&1 &
sleep 8

echo "  Starting ApiGateway..."
./gradlew :ApiGateway:bootRun > logs/apigateway.log 2>&1 &

echo ""
echo "⏳ Waiting for services to start (30 seconds)..."
sleep 30

echo ""
echo "======================================"
echo "✨ Lab05 Startup Complete!"
echo "======================================"
echo ""
echo "📊 Service Status:"
lsof -i :8081 > /dev/null 2>&1 && echo "  ✅ UserDetailService (8081)" || echo "  ⏳ UserDetailService (8081) - may still be starting"
lsof -i :8082 > /dev/null 2>&1 && echo "  ✅ FileService (8082)" || echo "  ⏳ FileService (8082) - may still be starting"
lsof -i :8083 > /dev/null 2>&1 && echo "  ✅ AIProcessingService (8083)" || echo "  ⏳ AIProcessingService (8083) - may still be starting"
lsof -i :8080 > /dev/null 2>&1 && echo "  ✅ ApiGateway (8080)" || echo "  ⏳ ApiGateway (8080) - may still be starting"

echo ""
echo "🌐 Access Points:"
echo "  • Keycloak:    http://localhost:9090 (admin/password)"
echo "  • MinIO:       http://localhost:9001 (minioadmin/minioadmin)"
echo "  • ApiGateway:  http://localhost:8080"
echo ""
echo "📝 Logs:"
echo "  tail -f logs/fileservice.log"
echo "  tail -f logs/aiprocessingservice.log"
echo ""
echo "⚙️  Next Steps:"
echo "  1. Configure Keycloak (see KEYCLOAK_AI_SETUP.md)"
echo "  2. Run ./check-status.sh to verify all services"
echo "  3. Run ./test-lab05.sh to test the system"
echo ""
echo "🛑 To stop: ./stop-app.sh"
echo ""

