#!/bin/bash

echo "========================================="
echo "🤖 AI Features Test - Lab05 G05"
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

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${BLUE}Step 1: Getting access token...${NC}"
TOKEN_RESPONSE=$(curl -s -X POST "$KEYCLOAK_URL/realms/$REALM/protocol/openid-connect/token" \
  -d "client_id=$CLIENT_ID" \
  -d "client_secret=$CLIENT_SECRET" \
  -d "grant_type=password" \
  -d "username=$USERNAME" \
  -d "password=$PASSWORD")

ACCESS_TOKEN=$(echo $TOKEN_RESPONSE | grep -o '"access_token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$ACCESS_TOKEN" ]; then
    echo -e "${RED}❌ Failed to get access token${NC}"
    exit 1
fi

echo -e "${GREEN}✓ Access token obtained${NC}"
echo ""

echo -e "${BLUE}Step 2: Creating test document...${NC}"
TEST_FILE="/tmp/ai_test_document.txt"
cat > $TEST_FILE << 'EOF'
CONFIDENTIAL: Q4 Financial Report 2024

Executive Summary:
Our Q4 revenue increased 25% year-over-year to $10 million. Operating expenses
were $7 million, resulting in a 30% profit margin. Key growth drivers included
successful expansion into Asian markets and the launch of our innovative new
product line.

Financial Highlights:
- Revenue: $10M (+25% YoY)
- Operating Expenses: $7M
- Profit Margin: 30%
- Customer Acquisition: +2,000 new customers

Strategic Initiatives:
The board has approved a $2M budget for R&D in 2025, with a focus on artificial
intelligence and machine learning capabilities to enhance our product offerings.

Market Position:
We have captured 15% market share in the enterprise segment, positioning us as
a strong competitor in the industry.
EOF

echo -e "${GREEN}✓ Test document created${NC}"
echo ""

echo -e "${BLUE}Step 3: Uploading file to system...${NC}"
UPLOAD_RESPONSE=$(curl -s -X POST "$GATEWAY_URL/api/v1/files/upload" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -F "file=@$TEST_FILE" \
  -F "filename=Q4_Financial_Report.txt")

FILE_ID=$(echo $UPLOAD_RESPONSE | grep -o '"fileId":"[^"]*"' | cut -d'"' -f4)
FILE_VERSION_ID=$(echo $UPLOAD_RESPONSE | grep -o '"fileVersionId":"[^"]*"' | cut -d'"' -f4)

if [ -z "$FILE_VERSION_ID" ]; then
    echo -e "${RED}❌ Failed to upload file${NC}"
    echo "Response: $UPLOAD_RESPONSE"
    exit 1
fi

echo -e "${GREEN}✓ File uploaded successfully${NC}"
echo "  File ID: $FILE_ID"
echo "  Version ID: $FILE_VERSION_ID"
echo ""

echo -e "${BLUE}Step 4: Waiting for AI processing...${NC}"
echo "  (AI service will process via Kafka)"
echo -n "  Waiting"

for i in {1..15}; do
    sleep 2
    echo -n "."
done
echo ""

echo -e "${GREEN}✓ Processing time elapsed${NC}"
echo ""

echo -e "${BLUE}Step 5: Retrieving AI metadata...${NC}"
METADATA_RESPONSE=$(curl -s -X GET "$GATEWAY_URL/api/v1/files/$FILE_VERSION_ID/ai-metadata" \
  -H "Authorization: Bearer $ACCESS_TOKEN")

echo ""
echo -e "${GREEN}========================================="
echo "✅ AI ANALYSIS RESULTS"
echo "=========================================${NC}"
echo ""
echo "$METADATA_RESPONSE" | python3 -m json.tool 2>/dev/null || echo "$METADATA_RESPONSE"
echo ""

# Parse results
STATUS=$(echo $METADATA_RESPONSE | grep -o '"processingStatus":"[^"]*"' | cut -d'"' -f4)
SENSITIVITY=$(echo $METADATA_RESPONSE | grep -o '"sensitivity":"[^"]*"' | cut -d'"' -f4)

if [ "$STATUS" = "COMPLETED" ]; then
    echo -e "${GREEN}✓ AI Processing: SUCCESS${NC}"
    echo -e "  Status: ${GREEN}$STATUS${NC}"
    echo -e "  Sensitivity: ${YELLOW}$SENSITIVITY${NC}"
    echo ""
    echo -e "${GREEN}🎉 AI features are working correctly!${NC}"
elif [ "$STATUS" = "PROCESSING" ]; then
    echo -e "${YELLOW}⏳ Still processing... Check again in a few seconds${NC}"
    echo "  Run: curl -H \"Authorization: Bearer $ACCESS_TOKEN\" http://localhost:8080/api/v1/files/$FILE_VERSION_ID/ai-metadata"
elif [ "$STATUS" = "FAILED" ]; then
    echo -e "${RED}❌ AI Processing: FAILED${NC}"
    echo "  Check logs: tail -f logs/aiprocessingservice.log"
else
    echo -e "${YELLOW}⚠ No AI metadata found${NC}"
    echo "  Status: ${STATUS:-NOT_FOUND}"
    echo "  This might mean:"
    echo "    1. AI service is still processing (wait a bit longer)"
    echo "    2. Kafka event not received (check Kafka logs)"
    echo "    3. Authorization issue (check service logs)"
    echo ""
    echo "  Troubleshooting:"
    echo "    - Check AI service: tail -f logs/aiprocessingservice.log"
    echo "    - Check Kafka: docker logs lab05-kafka"
fi

echo ""
echo -e "${BLUE}========================================="
echo "📊 Additional Information"
echo "=========================================${NC}"
echo ""
echo "Frontend: http://localhost:5173 (requires Node.js)"
echo "API Gateway: http://localhost:8080"
echo "Keycloak: http://localhost:9090"
echo ""
echo "Login credentials:"
echo "  Username: staff-user"
echo "  Password: password"
echo ""
echo "Monitor logs:"
echo "  tail -f logs/aiprocessingservice.log"
echo "  tail -f logs/fileservice.log"
echo ""

