#!/bin/bash

echo "========================================"
echo "Fix Keycloak SSL Requirement"
echo "========================================"
echo ""

KEYCLOAK_URL="http://localhost:9090"
ADMIN_USER="admin"
ADMIN_PASSWORD="password"
REALM_NAME="file-management"
KCADM="/opt/keycloak/bin/kcadm.sh"

echo "Step 1: Checking if Keycloak is running..."
if ! docker ps | grep -q lab05-keycloak; then
    echo "❌ Keycloak container is not running"
    echo "Please start services first: docker compose up -d"
    exit 1
fi
echo "✓ Keycloak is running"
echo ""

echo "Step 2: Logging in to Keycloak admin..."
docker exec lab05-keycloak $KCADM config credentials \
    --server http://localhost:8080 \
    --realm master \
    --user $ADMIN_USER \
    --password $ADMIN_PASSWORD 2>/dev/null

if [ $? -eq 0 ]; then
    echo "✓ Logged in successfully"
else
    echo "❌ Failed to log in to Keycloak"
    exit 1
fi
echo ""

echo "Step 3: Updating realm to disable SSL requirement..."
docker exec lab05-keycloak $KCADM update realms/$REALM_NAME \
    -s sslRequired=none \
    2>/dev/null

if [ $? -eq 0 ]; then
    echo "✓ SSL requirement disabled for realm: $REALM_NAME"
else
    echo "⚠ Failed to update realm (may need to create it first)"
    echo "Run: ./configure-keycloak.sh"
fi
echo ""

echo "Step 4: Verifying configuration..."
SSL_STATUS=$(docker exec lab05-keycloak $KCADM get realms/$REALM_NAME 2>/dev/null | grep -o '"sslRequired" : "[^"]*"' | cut -d'"' -f4)
echo "Current SSL requirement: $SSL_STATUS"
echo ""

if [ "$SSL_STATUS" = "none" ]; then
    echo "========================================"
    echo "✅ Fix Applied Successfully!"
    echo "========================================"
    echo ""
    echo "You can now restart the ApiGateway:"
    echo "  ./gradlew :ApiGateway:bootRun"
    echo ""
    echo "Or restart all services:"
    echo "  ./stop-app.sh && ./start-app.sh"
else
    echo "========================================"
    echo "⚠ SSL requirement may not be set correctly"
    echo "========================================"
    echo "Try running: ./configure-keycloak.sh"
fi
echo ""

