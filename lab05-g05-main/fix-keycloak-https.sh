#!/bin/bash

# Keycloak HTTPS Fix Script
# This script completely disables SSL/HTTPS requirements in Keycloak

echo "=========================================="
echo "Fixing Keycloak HTTPS Requirement"
echo "=========================================="
echo ""

# Step 1: Login to Keycloak admin CLI
echo "Step 1: Logging into Keycloak admin CLI..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh config credentials \
    --server http://localhost:8080 \
    --realm master \
    --user admin \
    --password password > /dev/null 2>&1

if [ $? -eq 0 ]; then
    echo "✓ Logged in successfully"
else
    echo "✗ Failed to login"
    exit 1
fi
echo ""

# Step 2: Disable SSL for master realm
echo "Step 2: Disabling SSL for master realm..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/master \
    -s sslRequired=NONE > /dev/null 2>&1
echo "✓ SSL disabled for master realm"
echo ""

# Step 3: Disable SSL for file-management realm
echo "Step 3: Disabling SSL for file-management realm..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/file-management \
    -s sslRequired=NONE > /dev/null 2>&1
echo "✓ SSL disabled for file-management realm"
echo ""

# Step 4: Verify settings
echo "Step 4: Verifying SSL settings..."
MASTER_SSL=$(docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh get realms/master --fields sslRequired 2>/dev/null | grep sslRequired | grep -o '"[^"]*"' | tail -1 | tr -d '"')
FILE_SSL=$(docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh get realms/file-management --fields sslRequired 2>/dev/null | grep sslRequired | grep -o '"[^"]*"' | tail -1 | tr -d '"')

echo "  Master realm sslRequired: $MASTER_SSL"
echo "  File-management realm sslRequired: $FILE_SSL"
echo ""

if [ "$MASTER_SSL" = "none" ] && [ "$FILE_SSL" = "none" ]; then
    echo "=========================================="
    echo "✓ SUCCESS! SSL/HTTPS is now disabled"
    echo "=========================================="
    echo ""
    echo "You can now access Keycloak at:"
    echo "  http://localhost:9090/admin"
    echo ""
    echo "Credentials:"
    echo "  Username: admin"
    echo "  Password: password"
    echo ""
    echo "IMPORTANT: If you still see 'HTTPS required':"
    echo "1. Clear your browser cache completely"
    echo "2. Close all browser windows"
    echo "3. Open a new incognito/private window"
    echo "4. Navigate to: http://localhost:9090/admin"
    echo "5. Make sure the URL starts with http:// not https://"
    echo ""
else
    echo "=========================================="
    echo "⚠ Warning: SSL settings may not be correct"
    echo "=========================================="
fi

