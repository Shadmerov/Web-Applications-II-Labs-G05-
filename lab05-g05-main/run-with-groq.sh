#!/bin/bash

# Lab05 Application Startup with Groq API Key
# This script sets up the Groq API key and starts all services

set -e  # Exit on error

# Set Groq API key
# Set your Groq API key: export OPENAI_API_KEY="gsk_..." or add it below
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"

# Configure to use Groq endpoint
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL="llama-3.3-70b-versatile"

echo "==================================="
echo "Lab05 Application Startup with Groq"
echo "==================================="
echo ""
echo "API Key: ${OPENAI_API_KEY:0:20}..."
echo "Endpoint: $SPRING_AI_OPENAI_BASE_URL"
echo "Model: $SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL"
echo ""

# Run the main startup script
./start-app.sh

