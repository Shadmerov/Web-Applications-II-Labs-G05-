#!/bin/bash

set -e

echo "========================================="
echo "Creating Keycloak Users"
echo "========================================="
echo ""

KEYCLOAK_URL="http://localhost:9090"
REALM_NAME="file-management"

# Get admin token
echo "Getting admin token..."
TOKEN_RESPONSE=$(curl -s -X POST "${KEYCLOAK_URL}/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "username=admin" \
  -d "password=password" \
  -d "grant_type=password" \
  -d "client_id=admin-cli")

TOKEN=$(echo $TOKEN_RESPONSE | grep -o '"access_token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
    echo "❌ Failed to get admin token"
    echo "Response: $TOKEN_RESPONSE"
    exit 1
fi

echo "✓ Got admin token"
echo ""

# Function to create user
create_user() {
    local username=$1
    local email=$2
    local firstname=$3
    local lastname=$4
    local password=$5
    local role=$6

    echo "Creating user: $username..."

    # Create user
    CREATE_RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "${KEYCLOAK_URL}/admin/realms/${REALM_NAME}/users" \
      -H "Authorization: Bearer ${TOKEN}" \
      -H "Content-Type: application/json" \
      -d "{
        \"username\": \"${username}\",
        \"email\": \"${email}\",
        \"firstName\": \"${firstname}\",
        \"lastName\": \"${lastname}\",
        \"enabled\": true,
        \"emailVerified\": true,
        \"credentials\": [{
          \"type\": \"password\",
          \"value\": \"${password}\",
          \"temporary\": false
        }]
      }")

    HTTP_CODE=$(echo "$CREATE_RESPONSE" | tail -n1)

    if [ "$HTTP_CODE" = "201" ]; then
        echo "  ✓ User created"

        # Get user ID
        USER_ID=$(curl -s -X GET "${KEYCLOAK_URL}/admin/realms/${REALM_NAME}/users?username=${username}" \
          -H "Authorization: Bearer ${TOKEN}" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)

        if [ ! -z "$USER_ID" ]; then
            # Get role ID
            ROLE_DATA=$(curl -s -X GET "${KEYCLOAK_URL}/admin/realms/${REALM_NAME}/roles/${role}" \
              -H "Authorization: Bearer ${TOKEN}")

            # Assign role
            curl -s -X POST "${KEYCLOAK_URL}/admin/realms/${REALM_NAME}/users/${USER_ID}/role-mappings/realm" \
              -H "Authorization: Bearer ${TOKEN}" \
              -H "Content-Type: application/json" \
              -d "[${ROLE_DATA}]" > /dev/null

            echo "  ✓ Role '${role}' assigned"
        fi
    elif [ "$HTTP_CODE" = "409" ]; then
        echo "  ⚠ User already exists"
    else
        echo "  ❌ Failed (HTTP $HTTP_CODE)"
        echo "  Response: $(echo "$CREATE_RESPONSE" | head -n-1)"
    fi
}

# Create users
echo "Creating test users..."
echo ""

create_user "admin-user" "admin@example.com" "Admin" "User" "password" "admin"
create_user "manager-user" "manager@example.com" "Manager" "User" "password" "manager"
create_user "staff-user" "staff@example.com" "Staff" "User" "password" "staff"

echo ""
echo "========================================="
echo "✅ User Creation Complete!"
echo "========================================="
echo ""
echo "👥 Test Users Created:"
echo "  Username: admin-user    | Password: password | Role: admin"
echo "  Username: manager-user  | Password: password | Role: manager"
echo "  Username: staff-user    | Password: password | Role: staff"
echo ""
echo "🧪 Test Authentication:"
echo "  curl -X POST ${KEYCLOAK_URL}/realms/${REALM_NAME}/protocol/openid-connect/token \\"
echo "    -d 'client_id=gateway-client' \\"
echo "    -d 'grant_type=password' \\"
echo "    -d 'username=staff-user' \\"
echo "    -d 'password=password'"
echo ""

