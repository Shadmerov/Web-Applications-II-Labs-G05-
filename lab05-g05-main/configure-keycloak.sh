#!/bin/bash

set -e

echo "========================================="
echo "Keycloak Configuration Script"
echo "========================================="
echo ""

KEYCLOAK_URL="http://localhost:9090"
ADMIN_USER="admin"
ADMIN_PASSWORD="password"
REALM_NAME="file-management"

echo "Waiting for Keycloak to be ready..."
sleep 5

# Check if Keycloak is accessible
if ! curl -s "$KEYCLOAK_URL" > /dev/null; then
    echo "❌ Error: Keycloak is not accessible at $KEYCLOAK_URL"
    echo "Please ensure Keycloak is running: docker compose up -d"
    exit 1
fi

echo "✓ Keycloak is accessible"
echo ""

# Use Keycloak Admin CLI inside the container
KCADM="/opt/keycloak/bin/kcadm.sh"

echo "Step 1: Logging in to Keycloak..."
docker exec lab05-keycloak $KCADM config credentials \
    --server http://localhost:8080 \
    --realm master \
    --user $ADMIN_USER \
    --password $ADMIN_PASSWORD 2>/dev/null

echo "✓ Logged in successfully"
echo ""

echo "Step 2: Creating realm '$REALM_NAME'..."
docker exec lab05-keycloak $KCADM create realms \
    -s realm=$REALM_NAME \
    -s enabled=true \
    -s displayName="File Management System" \
    -s sslRequired=none \
    2>/dev/null || echo "⚠ Realm may already exist"

# Ensure SSL is not required for the realm (allow HTTP)
docker exec lab05-keycloak $KCADM update realms/$REALM_NAME \
    -s sslRequired=none \
    2>/dev/null || true

echo "✓ Realm created or already exists (SSL requirement: NONE)"
echo ""

echo "Step 3: Creating realm roles..."
for role in admin manager staff; do
    docker exec lab05-keycloak $KCADM create roles \
        -r $REALM_NAME \
        -s name=$role \
        -s description="$role role" \
        2>/dev/null || echo "  ⚠ Role '$role' may already exist"
    echo "  ✓ Role: $role"
done
echo ""

echo "Step 4: Creating users..."

# Admin User
echo "  Creating admin-user..."
docker exec lab05-keycloak $KCADM create users \
    -r $REALM_NAME \
    -s username=admin-user \
    -s email=admin@example.com \
    -s firstName=Admin \
    -s lastName=User \
    -s enabled=true \
    -s emailVerified=true \
    2>/dev/null || echo "  ⚠ User may already exist"

docker exec lab05-keycloak $KCADM set-password \
    -r $REALM_NAME \
    --username admin-user \
    --new-password password \
    2>/dev/null || true

docker exec lab05-keycloak $KCADM add-roles \
    -r $REALM_NAME \
    --uusername admin-user \
    --rolename admin \
    2>/dev/null || true

echo "  ✓ admin-user created (password: password, role: admin)"

# Manager User
echo "  Creating manager-user..."
docker exec lab05-keycloak $KCADM create users \
    -r $REALM_NAME \
    -s username=manager-user \
    -s email=manager@example.com \
    -s firstName=Manager \
    -s lastName=User \
    -s enabled=true \
    -s emailVerified=true \
    2>/dev/null || echo "  ⚠ User may already exist"

docker exec lab05-keycloak $KCADM set-password \
    -r $REALM_NAME \
    --username manager-user \
    --new-password password \
    2>/dev/null || true

docker exec lab05-keycloak $KCADM add-roles \
    -r $REALM_NAME \
    --uusername manager-user \
    --rolename manager \
    2>/dev/null || true

echo "  ✓ manager-user created (password: password, role: manager)"

# Staff User
echo "  Creating staff-user..."
docker exec lab05-keycloak $KCADM create users \
    -r $REALM_NAME \
    -s username=staff-user \
    -s email=staff@example.com \
    -s firstName=Staff \
    -s lastName=User \
    -s enabled=true \
    -s emailVerified=true \
    2>/dev/null || echo "  ⚠ User may already exist"

docker exec lab05-keycloak $KCADM set-password \
    -r $REALM_NAME \
    --username staff-user \
    --new-password password \
    2>/dev/null || true

docker exec lab05-keycloak $KCADM add-roles \
    -r $REALM_NAME \
    --uusername staff-user \
    --rolename staff \
    2>/dev/null || true

echo "  ✓ staff-user created (password: password, role: staff)"
echo ""

echo "Step 5: Creating gateway-client..."
GATEWAY_CLIENT_ID=$(docker exec lab05-keycloak $KCADM create clients -r $REALM_NAME \
    -s clientId=gateway-client \
    -s name="API Gateway Client" \
    -s enabled=true \
    -s protocol=openid-connect \
    -s publicClient=false \
    -s standardFlowEnabled=true \
    -s directAccessGrantsEnabled=true \
    -s serviceAccountsEnabled=false \
    -s 'redirectUris=["http://localhost:8080/*","http://localhost:3000/*"]' \
    -s 'webOrigins=["http://localhost:8080","http://localhost:3000"]' \
    -s rootUrl="http://localhost:8080" \
    -s baseUrl="http://localhost:8080" \
    -i 2>/dev/null) || echo "  ⚠ Client may already exist"

if [ ! -z "$GATEWAY_CLIENT_ID" ]; then
    GATEWAY_SECRET=$(docker exec lab05-keycloak $KCADM get clients/$GATEWAY_CLIENT_ID/client-secret -r $REALM_NAME 2>/dev/null | grep -o '"value" : "[^"]*"' | cut -d'"' -f4)
    echo "  ✓ gateway-client created"
    echo "  📋 Client ID: gateway-client"
    echo "  🔑 Client Secret: $GATEWAY_SECRET"
else
    echo "  ⚠ gateway-client may already exist, fetching details..."
    GATEWAY_CLIENT_ID=$(docker exec lab05-keycloak $KCADM get clients -r $REALM_NAME --fields id,clientId 2>/dev/null | grep -B1 'gateway-client' | grep '"id"' | cut -d'"' -f4)
    if [ ! -z "$GATEWAY_CLIENT_ID" ]; then
        GATEWAY_SECRET=$(docker exec lab05-keycloak $KCADM get clients/$GATEWAY_CLIENT_ID/client-secret -r $REALM_NAME 2>/dev/null | grep -o '"value" : "[^"]*"' | cut -d'"' -f4)
        echo "  📋 Client ID: gateway-client"
        echo "  🔑 Client Secret: $GATEWAY_SECRET"
    fi
fi
echo ""

echo "Step 6: Creating fileservice-client (service account)..."
FILESERVICE_CLIENT_ID=$(docker exec lab05-keycloak $KCADM create clients -r $REALM_NAME \
    -s clientId=fileservice-client \
    -s name="FileService Service Account" \
    -s enabled=true \
    -s protocol=openid-connect \
    -s publicClient=false \
    -s standardFlowEnabled=false \
    -s directAccessGrantsEnabled=false \
    -s serviceAccountsEnabled=true \
    -i 2>/dev/null) || echo "  ⚠ Client may already exist"

if [ ! -z "$FILESERVICE_CLIENT_ID" ]; then
    FILESERVICE_SECRET=$(docker exec lab05-keycloak $KCADM get clients/$FILESERVICE_CLIENT_ID/client-secret -r $REALM_NAME 2>/dev/null | grep -o '"value" : "[^"]*"' | cut -d'"' -f4)

    # Assign staff role to service account
    docker exec lab05-keycloak $KCADM add-roles \
        -r $REALM_NAME \
        --uusername service-account-fileservice-client \
        --rolename staff \
        2>/dev/null || true

    echo "  ✓ fileservice-client created"
    echo "  📋 Client ID: fileservice-client"
    echo "  🔑 Client Secret: $FILESERVICE_SECRET"
else
    echo "  ⚠ fileservice-client may already exist, fetching details..."
    FILESERVICE_CLIENT_ID=$(docker exec lab05-keycloak $KCADM get clients -r $REALM_NAME --fields id,clientId 2>/dev/null | grep -B1 'fileservice-client' | grep '"id"' | cut -d'"' -f4)
    if [ ! -z "$FILESERVICE_CLIENT_ID" ]; then
        FILESERVICE_SECRET=$(docker exec lab05-keycloak $KCADM get clients/$FILESERVICE_CLIENT_ID/client-secret -r $REALM_NAME 2>/dev/null | grep -o '"value" : "[^"]*"' | cut -d'"' -f4)
        echo "  📋 Client ID: fileservice-client"
        echo "  🔑 Client Secret: $FILESERVICE_SECRET"
    fi
fi
echo ""

echo "========================================="
echo "✅ Keycloak Configuration Complete!"
echo "========================================="
echo ""
echo "📋 Summary:"
echo "  Realm: $REALM_NAME"
echo "  URL: $KEYCLOAK_URL"
echo ""
echo "👥 Test Users:"
echo "  Username: admin-user    | Password: password | Role: admin"
echo "  Username: manager-user  | Password: password | Role: manager"
echo "  Username: staff-user    | Password: password | Role: staff"
echo ""
echo "🔑 Clients:"
echo "  gateway-client (for API Gateway)"
echo "  fileservice-client (service account)"
echo ""
echo "🌐 Access:"
echo "  Admin Console: $KEYCLOAK_URL"
echo "  Login as: admin / password"
echo ""
echo "📝 Next Steps:"
echo "  1. Test login at: $KEYCLOAK_URL/realms/$REALM_NAME/account"
echo "  2. Get access token:"
echo "     curl -X POST $KEYCLOAK_URL/realms/$REALM_NAME/protocol/openid-connect/token \\"
echo "       -d 'client_id=gateway-client' \\"
echo "       -d 'client_secret=<CLIENT_SECRET>' \\"
echo "       -d 'grant_type=password' \\"
echo "       -d 'username=staff-user' \\"
echo "       -d 'password=password'"
echo ""

