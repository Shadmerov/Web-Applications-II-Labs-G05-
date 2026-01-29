#!/bin/bash

echo "========================================="
echo "AI Features Test Script"
echo "========================================="
echo ""

# Configuration
KEYCLOAK_URL="http://localhost:9090"
REALM="file-management"
CLIENT_ID="gateway-client"
CLIENT_SECRET="MxYoj87jP73lHdu4fuGvCNoCo4KuPaa3"
USERNAME="staff-user"
PASSWORD="password"
GATEWAY_URL="http://localhost:8080"
FILE_SERVICE_URL="http://localhost:8082"
AI_SERVICE_URL="http://localhost:8083"

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Step 1: Check if services are running
echo "Step 1: Checking services..."
services_ok=true

if ! curl -s http://localhost:9092 > /dev/null 2>&1 && ! nc -z localhost 9092 2>/dev/null; then
    echo -e "${RED}❌ Kafka not running${NC}"
    services_ok=false
else
    echo -e "${GREEN}✓ Kafka running${NC}"
fi

if ! curl -s $KEYCLOAK_URL > /dev/null 2>&1; then
    echo -e "${RED}❌ Keycloak not running${NC}"
    services_ok=false
else
    echo -e "${GREEN}✓ Keycloak running${NC}"
fi

if ! curl -s http://localhost:8080 > /dev/null 2>&1; then
    echo -e "${YELLOW}⚠ API Gateway not responding (may still be starting)${NC}"
fi

echo ""

# Step 2: Get access token
echo "Step 2: Getting access token..."
TOKEN_RESPONSE=$(curl -s -X POST "$KEYCLOAK_URL/realms/$REALM/protocol/openid-connect/token" \
  -d "client_id=$CLIENT_ID" \
  -d "client_secret=$CLIENT_SECRET" \
  -d "grant_type=password" \
  -d "username=$USERNAME" \
  -d "password=$PASSWORD" 2>/dev/null)

ACCESS_TOKEN=$(echo $TOKEN_RESPONSE | grep -o '"access_token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$ACCESS_TOKEN" ]; then
    echo -e "${RED}❌ Failed to get access token${NC}"
    echo "Response: $TOKEN_RESPONSE"
    echo ""
    echo "Make sure services are running:"
    echo "  1. Run: docker-compose up -d"
    echo "  2. Run: ./configure-keycloak.sh"
    echo "  3. Run: ./start-app.sh"
    exit 1
else
    echo -e "${GREEN}✓ Access token obtained${NC}"
    echo "Token: ${ACCESS_TOKEN:0:50}..."
fi

echo ""
echo "========================================="
echo "✅ Setup Complete!"
echo "========================================="
echo ""
echo "📋 Next Steps:"
echo ""
echo "1. Open the application:"
echo "   Frontend: http://localhost:5173"
echo "   API Gateway: http://localhost:8080"
echo ""
echo "2. Login with:"
echo "   Username: staff-user"
echo "   Password: password"
echo ""
echo "3. Test AI Features:"
echo "   a) Upload a text file with content like:"
echo "      'CONFIDENTIAL: Q4 revenue increased 25% to \$10M.'"
echo "   b) Click '🤖 View AI' button"
echo "   c) Watch real-time processing"
echo "   d) See AI-generated summary, tags, and sensitivity"
echo ""
echo "4. Test RAG Search:"
echo "   a) Click '🔍 AI Search' button"
echo "   b) Switch to 'Ask Question' mode"
echo "   c) Type: 'What are my documents about?'"
echo "   d) Get AI-generated answer with sources"
echo ""
echo "5. Monitor:"
echo "   Kafka UI: http://localhost:8080 (Kafka topics)"
echo "   Keycloak: http://localhost:9090 (admin/password)"
echo ""
echo "========================================="
echo ""

