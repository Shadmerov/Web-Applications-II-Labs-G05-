# Lab05 - AI-Powered Document Management System

**Course**: Web Applications II 2024-25 | **Group**: G05  

---

## 📖 Overview

An enterprise-grade file management system enhanced with **AI-powered document intelligence** and **semantic search capabilities**. Built using event-driven microservices architecture with Spring Boot, Apache Kafka, and Spring AI.

### What Makes This Special

- 🤖 **Automatic AI Analysis** - Every uploaded document gets summarized, tagged, and classified
- 🔍 **Smart Search** - Ask questions in natural language, get AI-generated answers with sources
- ⚡ **Real-time Processing** - Event-driven architecture processes files asynchronously
- 🎨 **Modern UI** - React frontend with real-time status updates and interactive search
- 🛡️ **Production-Ready** - Rate limiting, DLQ, OAuth2 security, comprehensive error handling

---

## 🎯 Key Features

### AI Document Intelligence
When you upload a text file, the system automatically:
- **Generates a summary** (3-6 sentences capturing key information)
- **Extracts tags** (5-10 relevant keywords for easy categorization)
- **Classifies sensitivity** (PUBLIC, INTERNAL, CONFIDENTIAL, HIGHLY_CONFIDENTIAL)

### RAG-Powered Semantic Search
- Ask questions like *"What are my Q4 revenue projections?"*
- Get AI-generated answers with source citations
- Search across all your documents semantically
- Access-controlled results (only your files)

### Production-Grade Features
- **Dead Letter Queue** - Failed messages retry 3 times then move to DLQ
- **Rate Limiting** - 20 requests/min to prevent LLM quota exhaustion
- **Real-time UI Updates** - Auto-polling shows processing status
- **Outbox Pattern** - Optional transactional event publishing with Debezium

---

## 🏗️ Architecture

```
┌──────────────┐
│    React     │  User Interface with AI Components
│   Frontend   │  
└──────┬───────┘
       │
┌──────▼────────────────────────────────────────┐
│            API Gateway (OAuth2)                │
└──┬─────────┬──────────────┬──────────────┬────┘
   │         │              │              │
   ▼         ▼              ▼              ▼
┌────┐   ┌──────┐   ┌────────────┐   ┌─────────┐
│User│   │ File │   │AI Processing│   │Keycloak │
│Svc │   │Service│   │  Service   │   │ (IAM)  │
└────┘   └───┬──┘   └──────┬─────┘   └─────────┘
             │             │
        ┌────▼─────┐  ┌────▼─────┐
        │PostgreSQL│  │  Kafka   │  Event Streaming
        │+pgvector │  │          │
        └──────────┘  └──────────┘
             │
        ┌────▼─────┐
        │  MinIO   │  Object Storage
        └──────────┘
```

### Event Flow
```
Upload → FileService → Kafka Event → AIProcessingService
                                    ↓
                        LLM Analysis (with rate limiting)
                                    ↓
                    Metadata ← FileService ← Response
                                    ↓
                            Frontend Display
```

---

## 🚀 Quick Start

### Prerequisites
- Java 21+
- Docker & Docker Compose
- Node.js 18+ (for frontend)
- LLM API Key ([Get free Groq key](https://console.groq.com))

### 1. Setup Environment

```bash
# Clone repository
git clone <repo-url>
cd lab05-g05

# Set API key (choose one)
export OPENAI_API_KEY="gsk_..."  # Groq (recommended for dev)
# export OPENAI_API_KEY="sk-..."  # OpenAI (for production)
```

### 2. Start Infrastructure

```bash
# Start all services (Kafka, PostgreSQL, Keycloak, MinIO)
docker-compose up -d

# Verify health
docker-compose ps  # All should show "healthy"
```

### 3. Configure Keycloak (One-Time)

```bash
# Access admin console
open http://localhost:9090
# Login: admin / password

# Create AI Worker Client:
Clients → Create Client
- Client ID: ai-worker-client
- Client authentication: ON
- Service accounts roles: ON

# Get secret from Credentials tab
# Update in AIProcessingService/src/main/resources/application.properties:
spring.security.oauth2.client.registration.keycloak.client-secret=<your-secret>

# Assign AI_WORKER role to service account
```

### 4. Run Services

```bash
# Build
./gradlew clean build

# Run backend services (separate terminals)
./gradlew :FileService:bootRun
./gradlew :AIProcessingService:bootRun
./gradlew :UserDetailService:bootRun
./gradlew :ApiGateway:bootRun

# Run frontend
cd FilePortalFrontend
npm install && npm run dev
```

### 5. Test It Out

1. **Open UI**: http://localhost:3000
2. **Upload a file**: Any text document
3. **Click "🤖 View AI"**: Watch real-time processing
4. **See results**: Summary, tags, sensitivity badge
5. **Try search**: Click "🔍 AI Search" and ask a question

---

## 🛠️ Technology Stack

| Layer | Technologies |
|-------|-------------|
| **Backend** | Spring Boot 3.4.1, Kotlin 2.1.0, Spring AI 1.0.0-M5 |
| **Frontend** | React 18, TypeScript, Vite |
| **Data** | PostgreSQL 16 + pgvector, MinIO |
| **Messaging** | Apache Kafka 3.7.0 |
| **Security** | Keycloak 26.0, OAuth2/OIDC |
| **AI/LLM** | OpenAI GPT-4, Groq Llama 3.3, or Ollama |
| **Tools** | Docker Compose, Gradle 9.1, Bucket4j (rate limiting) |

---

## ⚙️ Configuration

### AI Provider Setup

**Using Groq (Free, Fast - Recommended for Development)**
```properties
# AIProcessingService/src/main/resources/application.properties
spring.ai.openai.base-url=https://api.groq.com/openai/v1
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=llama-3.3-70b-versatile
```

**Using OpenAI (Production)**
```properties
spring.ai.openai.api-key=${OPENAI_API_KEY}
spring.ai.openai.chat.options.model=gpt-4
```

**Using Ollama (Self-Hosted)**
```bash
ollama pull llama3.3:70b
ollama serve

# In application.properties:
spring.ai.openai.base-url=http://localhost:11434/v1
spring.ai.openai.api-key=ollama
spring.ai.openai.chat.options.model=llama3.3:70b
```

### Rate Limiting
```properties
ai.rate-limit.enabled=true
ai.rate-limit.requests-per-minute=20
ai.rate-limit.burst-capacity=30
```

### Enable Outbox Pattern (Optional)

For guaranteed event delivery:
1. Edit `docker-compose.yaml`
2. Uncomment `kafka-connect` and `debezium-setup` (lines ~100-165)
3. Change `BOOTSTRAP_SERVERS: kafka:29092` → `kafka:19092`
4. Run: `docker-compose up -d`

---

## 📚 API Reference

### Upload File
```http
POST /api/v1/files/upload
Headers:
  Upload-Length: <bytes>
  Upload-Metadata: filename <base64>, filetype <base64>
  Authorization: Bearer <token>
```

### Get AI Metadata
```http
GET /api/v1/files/{fileVersionId}/ai-metadata

Response:
{
  "summary": "Document discusses...",
  "tags": ["finance", "Q4", "report"],
  "sensitivity": "CONFIDENTIAL",
  "processingStatus": "COMPLETED"
}
```

### RAG Query (Ask Question)
```http
POST /api/v1/ai/query
Body: { "question": "What are my financial docs about?", "topK": 5 }

Response:
{
  "answer": "Your financial documents show...",
  "sources": [
    {
      "fileName": "Q4_Report.txt",
      "relevanceScore": 0.94,
      "excerpt": "..."
    }
  ]
}
```

### Semantic Search
```http
POST /api/v1/ai/search
Body: { "query": "financial reports", "topK": 10 }

Response:
{
  "results": [
    {
      "fileName": "Budget_2024.xlsx",
      "relevanceScore": 0.89,
      "excerpt": "...",
      "sensitivity": "CONFIDENTIAL"
    }
  ]
}
```

---

## 🧪 Testing

### Quick Test
```bash
# Create test file
cat > test.txt << EOF
CONFIDENTIAL: Q4 revenue increased 25% to $10M.
Operating expenses were $7M with 30% profit margin.
EOF

# Upload via UI
open http://localhost:5173

# Expected AI output:
# Summary: 3-6 sentences about Q4 performance
# Tags: ["financial", "Q4", "revenue", "profit", ...]
# Sensitivity: CONFIDENTIAL (orange badge)
```

### Monitor Processing
```bash
# Watch Kafka events
open http://localhost:8080  # Kafka UI

# Watch AI service logs
docker-compose logs -f aiprocessing-service

# Check DLQ (should be empty if all successful)
# Kafka UI → Topics → file-upload.completed-dlq
```

### Test Rate Limiting
```bash
# Upload 25 files quickly
# After ~20 files, logs will show:
# "Rate limit exceeded. Waiting for permit..."
# "Rate limit check passed" (after waiting)
```

### Automated Tests
```bash
./gradlew test
./gradlew test jacocoTestReport
open FileService/build/reports/jacoco/test/html/index.html
```

---

## 🎨 Frontend Features

### AI Metadata Display
- **Real-time status**: PENDING → PROCESSING → COMPLETED/FAILED
- **Auto-polling**: Updates every 5 seconds while processing
- **Color-coded badges**: 
  - 🟢 PUBLIC (Green)
  - 🔵 INTERNAL (Blue)  
  - 🟠 CONFIDENTIAL (Orange)
  - 🔴 HIGHLY_CONFIDENTIAL (Red)
- **Formatted summary**: Clean, readable presentation
- **Tag cloud**: Hover effects, interactive display

### RAG Search Modal
- **Two modes**: 
  - 💬 Ask Question (get AI answers)
  - 📄 Find Documents (semantic search)
- **Real-time results**: Loading indicators, smooth animations
- **Relevance scoring**: Shows how well each document matches
- **Source attribution**: Links to original documents
- **Modern UI**: Gradient design, responsive layout

---

## 🏭 Production Considerations

### Security
- ✅ OAuth2/OIDC authentication throughout
- ✅ Role-based access control (RBAC)
- ✅ Client credentials flow for service-to-service
- ✅ Secure secrets management with environment variables

### Reliability
- ✅ Dead Letter Queue after 3 retries
- ✅ Manual Kafka acknowledgment (at-least-once delivery)
- ✅ Graceful degradation (uploads work even if AI is down)
- ✅ Idempotent processing (safe to retry)

### Performance
- ✅ Rate limiting prevents API quota exhaustion
- ✅ Asynchronous processing (non-blocking uploads)
- ✅ Vector indexing for fast semantic search
- ✅ Horizontal scaling ready (stateless services)

### Monitoring
- Kafka UI: http://localhost:8080 (topic monitoring)
- Actuator: `/actuator/health`, `/actuator/metrics`
- Rate limit stats: `/api/v1/rate-limit/stats`

---

## ✅ Feature Checklist

### Mandatory Requirements
- ✅ All Lab04 features (file upload, sharing, permissions)
- ✅ Apache Kafka event streaming
- ✅ Event publishing on file upload
- ✅ AIProcessingService microservice
- ✅ OAuth2 machine-to-machine authentication
- ✅ Spring AI integration
- ✅ AI metadata generation (summary, tags, sensitivity)

### Optional Features (Bonus)
- ✅ RAG with pgvector (semantic search + Q&A)
- ✅ Outbox pattern infrastructure (ready to enable)

### Extra Features (Beyond Requirements)
- ✅ Frontend AI metadata display
- ✅ RAG search UI with dual modes
- ✅ Dead Letter Queue for fault tolerance
- ✅ API rate limiting for cost control
- ✅ Real-time status polling
- ✅ Comprehensive documentation

---

## 🐛 Troubleshooting

### Kafka Connection Issues
```bash
# Check Kafka is healthy
docker-compose ps kafka

# Restart Kafka
docker-compose restart kafka

# Verify bootstrap servers in application.properties
spring.kafka.bootstrap-servers=localhost:9092
```

### AI Service Not Processing
```bash
# Check API key is set
echo $OPENAI_API_KEY

# Verify Keycloak client secret is correct
# Check AIProcessingService logs
docker-compose logs aiprocessing-service

# Test LLM connectivity
curl https://api.groq.com/openai/v1/models \
  -H "Authorization: Bearer $OPENAI_API_KEY"
```

### Frontend Not Showing Metadata
```bash
# Check API endpoint
curl http://localhost:8082/api/v1/files/{fileVersionId}/ai-metadata \
  -H "Authorization: Bearer $TOKEN"

# Verify CORS is enabled
# Check browser console for errors
```

### Rate Limiting Too Strict
```properties
# Increase limits in application.properties
ai.rate-limit.requests-per-minute=50
ai.rate-limit.burst-capacity=100

# Or disable temporarily
ai.rate-limit.enabled=false
```
