#!/bin/bash

# Test script for Lab05 Event-Driven AI Processing

set -e

echo "=================================="
echo "Lab05 Test Script"
echo "=================================="
echo ""

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Function to print colored output
print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_info() {
    echo -e "${YELLOW}ℹ $1${NC}"
}

# Check if services are running
print_info "Checking services..."

# Check Kafka
if curl -s http://localhost:8080 > /dev/null; then
    print_success "Kafka UI is running (port 8080)"
else
    print_error "Kafka UI is not accessible"
fi

# Check Keycloak
if curl -s http://localhost:9090 > /dev/null; then
    print_success "Keycloak is running (port 9090)"
else
    print_error "Keycloak is not accessible"
fi

# Check FileService
if curl -s http://localhost:8082/actuator/health > /dev/null 2>&1; then
    print_success "FileService is running (port 8082)"
else
    print_error "FileService is not accessible"
fi

# Check AIProcessingService
if curl -s http://localhost:8083/actuator/health > /dev/null 2>&1; then
    print_success "AIProcessingService is running (port 8083)"
else
    print_error "AIProcessingService might not be running (port 8083)"
fi

echo ""
print_info "To test the full pipeline:"
echo ""
echo "1. Get a token from Keycloak:"
echo "   TOKEN=\$(curl -X POST http://localhost:9090/realms/file-management/protocol/openid-connect/token \\"
echo "     -d 'grant_type=password' \\"
echo "     -d 'client_id=your-client' \\"
echo "     -d 'username=testuser' \\"
echo "     -d 'password=password' | jq -r '.access_token')"
echo ""
echo "2. Create a test document:"
echo "   echo 'This is a confidential financial report.' > test.txt"
echo ""
echo "3. Upload via FileService API (TUS protocol)"
echo ""
echo "4. Check Kafka UI to see the event:"
echo "   open http://localhost:8080"
echo ""
echo "5. Monitor AIProcessingService logs:"
echo "   ./gradlew :AIProcessingService:bootRun"
echo ""
echo "6. Verify metadata was generated:"
echo "   curl http://localhost:8082/api/v1/files/{fileId}/ai-metadata \\"
echo "     -H \"Authorization: Bearer \$TOKEN\""
echo ""

print_info "Quick links:"
echo "  - Kafka UI: http://localhost:8080"
echo "  - Keycloak: http://localhost:9090 (admin/password)"
echo "  - MinIO: http://localhost:9001 (minioadmin/minioadmin)"
echo ""

print_info "Environment variables needed:"
echo "  export OPENAI_API_KEY=\"your-key-here\""
echo "  # OR for Groq:"
echo "  export OPENAI_API_KEY=\"gsk_...\""
echo ""
