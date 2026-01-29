#!/bin/bash

OUTPUT_FILE="test-results.txt"

{
    echo "======================================="
    echo "Lab05 System Test Results"
    echo "Date: $(date)"
    echo "======================================="
    echo ""

    # 1. Docker Services
    echo "1. DOCKER SERVICES:"
    echo "-------------------"
    docker ps --format "table {{.Names}}\t{{.Status}}" 2>&1
    echo ""

    # 2. Check ports
    echo "2. PORT STATUS:"
    echo "---------------"
    for port in 5432 9000 9090 9092 8080 8081 8082 8083; do
        if lsof -i :$port > /dev/null 2>&1; then
            echo "✓ Port $port: LISTENING"
        else
            echo "✗ Port $port: NOT LISTENING"
        fi
    done
    echo ""

    # 3. Check services in logs
    echo "3. SPRING BOOT SERVICES (from logs):"
    echo "------------------------------------"
    for service in fileservice userdetailservice aiprocessingservice apigateway; do
        if [ -f "logs/${service}.log" ]; then
            if grep -q "Started.*Application" "logs/${service}.log" 2>/dev/null; then
                echo "✓ ${service}: STARTED"
            else
                echo "⚠ ${service}: STARTING or FAILED (check logs/${service}.log)"
            fi
        else
            echo "✗ ${service}: NO LOG FILE"
        fi
    done
    echo ""

    # 4. Test HTTP endpoints
    echo "4. HTTP ENDPOINT TESTS:"
    echo "-----------------------"

    # Keycloak
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:9090 --max-time 3)
    if [ "$STATUS" = "200" ] || [ "$STATUS" = "302" ]; then
        echo "✓ Keycloak (9090): $STATUS"
    else
        echo "✗ Keycloak (9090): $STATUS"
    fi

    # MinIO
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:9001 --max-time 3)
    if [ "$STATUS" = "200" ] || [ "$STATUS" = "302" ]; then
        echo "✓ MinIO Console (9001): $STATUS"
    else
        echo "✗ MinIO Console (9001): $STATUS"
    fi

    # FileService health
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8082/actuator/health --max-time 3)
    if [ "$STATUS" = "200" ]; then
        echo "✓ FileService Health (8082): $STATUS"
    else
        echo "⚠ FileService Health (8082): $STATUS"
    fi

    # UserDetailService health
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8081/actuator/health --max-time 3)
    if [ "$STATUS" = "200" ]; then
        echo "✓ UserDetailService Health (8081): $STATUS"
    else
        echo "⚠ UserDetailService Health (8081): $STATUS"
    fi

    # AIProcessingService health
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8083/actuator/health --max-time 3)
    if [ "$STATUS" = "200" ]; then
        echo "✓ AIProcessingService Health (8083): $STATUS"
    else
        echo "⚠ AIProcessingService Health (8083): $STATUS"
    fi

    echo ""
    echo "5. KAFKA STATUS:"
    echo "----------------"
    docker exec lab05-kafka kafka-topics.sh --bootstrap-server localhost:9092 --list 2>&1 | head -10

    echo ""
    echo "======================================="
    echo "TEST COMPLETE"
    echo "======================================="
    echo ""
    echo "📁 Log files location: logs/"
    echo "📊 Full test results saved to: $OUTPUT_FILE"
    echo ""

} | tee "$OUTPUT_FILE"

echo "Test results saved to $OUTPUT_FILE"

