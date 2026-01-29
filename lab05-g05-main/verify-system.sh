#!/bin/bash
# Complete verification checklist for Lab05

echo "======================================"
echo "📋 Lab05 System Verification"
echo "======================================"
echo ""

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

check_pass() {
    echo -e "  ${GREEN}✅ $1${NC}"
}

check_fail() {
    echo -e "  ${RED}❌ $1${NC}"
}

check_warn() {
    echo -e "  ${YELLOW}⚠️  $1${NC}"
}

# 1. Check Docker
echo "1️⃣ Checking Docker..."
if docker info > /dev/null 2>&1; then
    check_pass "Docker is running"
else
    check_fail "Docker is not running"
    echo ""
    echo "Please start Docker Desktop and try again"
    exit 1
fi

# 2. Check Docker Services
echo ""
echo "2️⃣ Checking Docker Services..."

if docker ps | grep -q lab05-postgres; then
    check_pass "PostgreSQL is running"
else
    check_fail "PostgreSQL is not running"
fi

if docker ps | grep -q lab05-kafka; then
    check_pass "Kafka is running"
else
    check_fail "Kafka is not running"
fi

if docker ps | grep -q lab05-minio; then
    check_pass "MinIO is running"
else
    check_fail "MinIO is not running"
fi

if docker ps | grep -q lab05-keycloak; then
    check_pass "Keycloak is running"
else
    check_fail "Keycloak is not running"
fi

# 3. Check Kafka Connectivity
echo ""
echo "3️⃣ Checking Kafka Connectivity..."
if docker exec lab05-kafka kafka-broker-api-versions.sh --bootstrap-server localhost:9092 > /dev/null 2>&1; then
    check_pass "Kafka broker is responsive"

    # List topics
    TOPICS=$(docker exec lab05-kafka kafka-topics.sh --bootstrap-server localhost:9092 --list 2>/dev/null)
    if [ ! -z "$TOPICS" ]; then
        check_pass "Kafka topics accessible"
        echo "     Topics: $TOPICS"
    else
        check_warn "No topics created yet (normal on first run)"
    fi
else
    check_fail "Cannot connect to Kafka broker"
fi

# 4. Check Spring Boot Services
echo ""
echo "4️⃣ Checking Spring Boot Services..."

if lsof -i :8081 > /dev/null 2>&1; then
    check_pass "UserDetailService (8081) is running"
else
    check_warn "UserDetailService (8081) is not running"
fi

if lsof -i :8082 > /dev/null 2>&1; then
    check_pass "FileService (8082) is running"
else
    check_warn "FileService (8082) is not running"
fi

if lsof -i :8083 > /dev/null 2>&1; then
    check_pass "AIProcessingService (8083) is running"
else
    check_warn "AIProcessingService (8083) is not running"
fi

if lsof -i :8080 > /dev/null 2>&1; then
    check_pass "Port 8080 in use (ApiGateway or Kafka UI)"
else
    check_warn "Port 8080 not in use"
fi

# 5. Check Environment Variables
echo ""
echo "5️⃣ Checking Configuration..."

if [ ! -z "$OPENAI_API_KEY" ]; then
    check_pass "OPENAI_API_KEY is set"
else
    check_warn "OPENAI_API_KEY not set in current shell"
    echo "     (It should be set when services start)"
fi

# 6. Test Web Endpoints
echo ""
echo "6️⃣ Testing Web Endpoints..."

if curl -s http://localhost:9090 > /dev/null 2>&1; then
    check_pass "Keycloak is accessible (http://localhost:9090)"
else
    check_fail "Keycloak is not accessible"
fi

if curl -s http://localhost:9001 > /dev/null 2>&1; then
    check_pass "MinIO Console is accessible (http://localhost:9001)"
else
    check_fail "MinIO Console is not accessible"
fi

if curl -s http://localhost:8080 > /dev/null 2>&1; then
    check_pass "Port 8080 is accessible"
else
    check_warn "Port 8080 is not accessible"
fi

# 7. Check Log Files
echo ""
echo "7️⃣ Checking Log Files..."

if [ -d logs ]; then
    check_pass "Logs directory exists"

    if [ -f logs/fileservice.log ]; then
        check_pass "FileService log exists"
        if tail -1 logs/fileservice.log | grep -q "Started"; then
            check_pass "FileService started successfully"
        fi
    fi

    if [ -f logs/aiprocessingservice.log ]; then
        check_pass "AIProcessingService log exists"
        if tail -1 logs/aiprocessingservice.log | grep -q "Started"; then
            check_pass "AIProcessingService started successfully"
        fi
    fi
else
    check_warn "Logs directory not found (normal if services not started)"
fi

# Summary
echo ""
echo "======================================"
echo "📊 Summary"
echo "======================================"

# Count running Docker containers
DOCKER_COUNT=$(docker ps | grep lab05 | wc -l | tr -d ' ')
echo "Docker Services: $DOCKER_COUNT/5 running"

# Count running Spring Boot services
SPRING_COUNT=0
lsof -i :8081 > /dev/null 2>&1 && SPRING_COUNT=$((SPRING_COUNT+1))
lsof -i :8082 > /dev/null 2>&1 && SPRING_COUNT=$((SPRING_COUNT+1))
lsof -i :8083 > /dev/null 2>&1 && SPRING_COUNT=$((SPRING_COUNT+1))
lsof -i :8080 > /dev/null 2>&1 && SPRING_COUNT=$((SPRING_COUNT+1))
echo "Spring Boot Services: $SPRING_COUNT/4 running"

echo ""
echo "======================================"
echo "Next Steps:"
echo "======================================"

if [ "$DOCKER_COUNT" -lt "5" ]; then
    echo "• Run: ./fix-kafka.sh"
fi

if [ "$SPRING_COUNT" -lt "4" ]; then
    echo "• Run: ./start-groq.sh"
fi

if [ "$DOCKER_COUNT" -ge "5" ] && [ "$SPRING_COUNT" -ge "4" ]; then
    echo "✨ All systems operational!"
    echo ""
    echo "Access your application:"
    echo "  • Keycloak:    http://localhost:9090"
    echo "  • MinIO:       http://localhost:9001"
    echo "  • Kafka UI:    http://localhost:8080"
    echo "  • API Gateway: http://localhost:8080"
    echo ""
    echo "Next: Configure Keycloak (see KEYCLOAK_AI_SETUP.md)"
fi

echo ""

