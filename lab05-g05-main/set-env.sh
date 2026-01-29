#!/bin/bash

# Lab05 Environment Configuration
# This file sets up the necessary environment variables for the system

# Groq API Key for AI Processing
export OPENAI_API_KEY="${OPENAI_API_KEY:-YOUR_GROQ_API_KEY}"

# Spring AI Configuration (uses OpenAI-compatible API)
export SPRING_AI_OPENAI_BASE_URL="https://api.groq.com/openai/v1"
export SPRING_AI_OPENAI_API_KEY="$OPENAI_API_KEY"

echo "✓ Environment variables configured"
echo "  OPENAI_API_KEY: ${OPENAI_API_KEY:0:10}..."
echo "  SPRING_AI_OPENAI_BASE_URL: $SPRING_AI_OPENAI_BASE_URL"

