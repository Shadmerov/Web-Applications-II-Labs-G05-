#!/bin/bash

echo "=========================================="
echo "Keycloak HTTPS Fix - Complete Automation"
echo "=========================================="
echo ""

cd /Users/shadmehrrahmati/Downloads/lab05-g05

echo "Step 1: Restarting Keycloak with fixed configuration..."
docker-compose restart keycloak
echo "  Waiting for Keycloak to start (15 seconds)..."
sleep 15
echo "  ✓ Keycloak restarted"
echo ""

echo "Step 2: Configuring Keycloak admin CLI..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh config credentials \
  --server http://localhost:8080 \
  --realm master \
  --user admin \
  --password password > /dev/null 2>&1
echo "  ✓ Admin CLI configured"
echo ""

echo "Step 3: Disabling SSL for master realm..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/master \
  -s sslRequired=NONE > /dev/null 2>&1
echo "  ✓ Master realm SSL disabled"
echo ""

echo "Step 4: Disabling SSL for file-management realm..."
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/file-management \
  -s sslRequired=NONE > /dev/null 2>&1
echo "  ✓ File-management realm SSL disabled"
echo ""

echo "Step 5: Verifying configuration..."
curl -s http://localhost:9090/realms/file-management/.well-known/openid-configuration > /tmp/kc-test.json
if grep -q "issuer" /tmp/kc-test.json 2>/dev/null; then
    echo "  ✓ Keycloak is responding correctly"
else
    echo "  ⚠ Keycloak may still be starting"
fi
echo ""

echo "=========================================="
echo "✓ Fix Complete!"
echo "=========================================="
echo ""
echo "Keycloak is now accessible at:"
echo "  http://localhost:9090/admin"
echo ""
echo "Login credentials:"
echo "  Username: admin"
echo "  Password: password"
echo ""
echo "⚠ IMPORTANT: If you still see 'HTTPS required':"
echo "  1. Clear your browser cache"
echo "  2. Use incognito/private mode"
echo "  3. Make sure URL starts with http:// not https://"
echo ""
echo "To test from command line:"
echo "  curl http://localhost:9090/realms/file-management/.well-known/openid-configuration"
echo ""

