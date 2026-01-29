#!/bin/bash

echo "=========================================="
echo "Keycloak Access Test"
echo "=========================================="
echo ""

echo "1. Testing Keycloak Endpoints:"
echo "   ----------------------------"

# Test root
echo -n "   Root endpoint (http://localhost:9090): "
if curl -s -o /dev/null -w "%{http_code}" http://localhost:9090/ | grep -q "302\|200"; then
    echo "✓ OK"
else
    echo "✗ FAILED"
fi

# Test admin console
echo -n "   Admin console (http://localhost:9090/admin): "
if curl -s -o /dev/null -w "%{http_code}" http://localhost:9090/admin/ | grep -q "302\|200"; then
    echo "✓ OK"
else
    echo "✗ FAILED"
fi

# Test realm endpoint
echo -n "   File-management realm: "
if curl -s http://localhost:9090/realms/file-management/.well-known/openid-configuration | grep -q "issuer"; then
    echo "✓ OK"
else
    echo "✗ FAILED"
fi

echo ""
echo "2. Realm SSL Settings:"
echo "   ----------------------------"
echo -n "   Master realm: "
docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user admin --password password > /dev/null 2>&1
SSL_MASTER=$(docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh get realms/master --fields sslRequired 2>/dev/null | grep sslRequired | cut -d'"' -f4)
echo "sslRequired=$SSL_MASTER"

echo -n "   File-management realm: "
SSL_FILE=$(docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh get realms/file-management --fields sslRequired 2>/dev/null | grep sslRequired | cut -d'"' -f4)
echo "sslRequired=$SSL_FILE"

echo ""
echo "3. Access URLs:"
echo "   ----------------------------"
echo "   Admin Console:  http://localhost:9090/admin"
echo "   Username:       admin"
echo "   Password:       password"
echo ""
echo "   Realm:          http://localhost:9090/realms/file-management"
echo ""

echo "4. Browser Test:"
echo "   ----------------------------"
echo "   Please open your browser and navigate to:"
echo "   http://localhost:9090/admin"
echo ""
echo "   If you see 'HTTPS required' error:"
echo "   1. Clear your browser cache"
echo "   2. Try in incognito/private mode"
echo "   3. Try a different browser"
echo "   4. Make sure you're using http:// not https://"
echo ""

echo "5. Quick Fix Commands:"
echo "   ----------------------------"
echo "   If still seeing HTTPS errors, run:"
echo "   docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user admin --password password"
echo "   docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/master -s sslRequired=NONE"
echo "   docker exec lab05-keycloak /opt/keycloak/bin/kcadm.sh update realms/file-management -s sslRequired=NONE"
echo ""

echo "=========================================="
echo "Test Complete"
echo "=========================================="

