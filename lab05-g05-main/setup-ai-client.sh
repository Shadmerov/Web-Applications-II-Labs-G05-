#!/bin/bash

KCADM="/opt/keycloak/bin/kcadm.sh"
REALM="file-management"

echo "Creating ai-worker-client..."

# Create the client
AI_CLIENT_ID=$(docker exec lab05-keycloak $KCADM create clients -r $REALM \
  -s clientId=ai-worker-client \
  -s name="AI Worker Service Account" \
  -s enabled=true \
  -s protocol=openid-connect \
  -s publicClient=false \
  -s standardFlowEnabled=false \
  -s directAccessGrantsEnabled=false \
  -s serviceAccountsEnabled=true \
  -i 2>/dev/null) || {
    echo "Client may already exist, fetching ID..."
    AI_CLIENT_ID=$(docker exec lab05-keycloak $KCADM get clients -r $REALM 2>/dev/null | jq -r '.[] | select(.clientId=="ai-worker-client") | .id')
}

if [ -z "$AI_CLIENT_ID" ]; then
    echo "❌ Failed to create/find ai-worker-client"
    exit 1
fi

# Get the client secret
AI_SECRET=$(docker exec lab05-keycloak $KCADM get clients/$AI_CLIENT_ID/client-secret -r $REALM 2>/dev/null | jq -r '.value')

echo ""
echo "✅ AI Worker Client Configuration:"
echo "  Client ID: ai-worker-client"
echo "  Client Secret: $AI_SECRET"
echo ""
echo "Update AIProcessingService/src/main/resources/application.properties:"
echo "  spring.security.oauth2.client.registration.keycloak.client-secret=$AI_SECRET"

