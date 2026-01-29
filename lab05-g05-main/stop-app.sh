#!/bin/bash

# Lab05 Application Stop Script
# This script stops all running services

echo "==================================="
echo "Lab05 Application Shutdown"
echo "==================================="
echo ""

# Stop Spring Boot services
if [ -f .pids ]; then
    echo "Stopping Spring Boot services..."
    while read pid; do
        if ps -p $pid > /dev/null 2>&1; then
            echo "Stopping process $pid..."
            kill $pid 2>/dev/null || kill -9 $pid 2>/dev/null
        fi
    done < .pids
    rm .pids
    echo "Spring Boot services stopped ✓"
else
    echo "No PID file found. Trying to find and stop services..."
    pkill -f "FileService:bootRun" 2>/dev/null
    pkill -f "UserDetailService:bootRun" 2>/dev/null
    pkill -f "AIProcessingService:bootRun" 2>/dev/null
    pkill -f "ApiGateway:bootRun" 2>/dev/null
fi

echo ""
echo "Stopping Docker services..."
docker-compose down

echo ""
echo "==================================="
echo "All services stopped"
echo "==================================="
echo ""
echo "To restart, run: ./start-app.sh"

