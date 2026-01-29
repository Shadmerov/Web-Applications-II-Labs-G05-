# Web Applications II — Labs (G05)

A **full-stack progression** of labs building a production-style file management system: from a TUS resumable upload server, through persistence and microservices, to OAuth2-secured APIs, a React frontend, and an **AI-powered document intelligence** backend.

All projects use **Kotlin**, **Spring Boot**, and **Gradle**. Frontends use **React** + **TypeScript** + **Vite**.

---

## Overview

| Lab | Description | Key Tech |
|-----|-------------|----------|
| **[Lab 01](#lab-01---tus-upload-server)** | TUS protocol upload server (in-memory) | Spring Boot, Kotlin |
| **[Lab 02](#lab-02---tus-upload-server--persistence)** | TUS + PostgreSQL + MinIO, REST CRUD | JPA, MinIO, Docker |
| **[Lab 03](#lab-03---microservices-file-management)** | FileService + UserDetailService, versioning, sharing | Microservices, Flyway |
| **[Lab 04](#lab-04---oauth2--api-gateway--frontend)** | API Gateway, Keycloak OAuth2/OIDC, React app | Keycloak, React, OAuth2 |
| **[Lab 05](#lab-05---ai-powered-document-system)** | Kafka, AI metadata, RAG search, DLQ, rate limiting | Kafka, Spring AI, pgvector |

Each lab extends the previous one; later labs assume concepts from earlier ones.

---

## Repository Structure

```
WEB/
├── lab01-g05-main/     # TUS upload server (standalone)
├── lab02-g05-main/     # TUS + PostgreSQL + MinIO + REST CRUD
├── lab03-g05-main/     # FileService + UserDetailService
├── lab04-g05-main/     # + API Gateway, Keycloak, React frontend
├── lab05-g05-main/     # + Kafka, AI processing, RAG search
└── README.md           # This file
```

Each `labXX-g05-main/` folder is **self-contained**: own Gradle build, Docker setup, and README.

---

## Lab 01 — TUS Upload Server

**Resumable file uploads** via the [TUS protocol](https://tus.io) v1.0.0.

- **Endpoints**: OPTIONS, POST, HEAD, PATCH, DELETE on `/uploads`
- **Extensions**: creation, termination, expiration
- **Storage**: In-memory metadata, file-based uploads
- **Error handling**: RFC 7807 Problem Details

**Run:** `./gradlew bootRun` in `lab01-g05-main/TusUploaderService` → `http://localhost:8080`

📄 **[Lab 01 README](./lab01-g05-main/README.md)** — API, design, testing.

---

## Lab 02 — TUS Upload Server + Persistence

**Lab 01** + **hybrid persistence** and a **REST CRUD API** for file metadata.

- **PostgreSQL**: Upload metadata, JPA entities
- **MinIO**: Chunks and final objects (S3-compatible)
- **REST API**: `GET/PATCH/DELETE /api/v1/files`, pagination, filters
- **Docker Compose**: PostgreSQL + MinIO for local dev

**Run:** `docker-compose up -d` then `./gradlew bootRun` in `lab02-g05-main/TusUploaderService` → `http://localhost:8080`

📄 **[Lab 02 README](./lab02-g05-main/README.md)** — Data model, storage, CRUD API.

---

## Lab 03 — Microservices File Management

**Two Spring Boot services**: **FileService** and **UserDetailService**.

- **FileService**: TUS uploads, **file versioning**, **sharing** (READ/WRITE), MinIO, PostgreSQL
- **UserDetailService**: User CRUD, consumed by FileService for ownership and sharing
- **REST between services**: FileService → UserDetailService for user validation
- **Flyway** migrations, **OpenAPI/Swagger**

**Run:** `docker compose up -d`, then `./gradlew :UserDetailService:bootRun` and `./gradlew :FileService:bootRun` from `lab03-g05-main/`.

📄 **[Lab 03 README](./lab03-g05-main/README.md)** — Architecture, data model, versioning, sharing.

---

## Lab 04 — OAuth2 + API Gateway + Frontend

**Lab 03** + **API Gateway**, **Keycloak** (OAuth2/OIDC), and a **React** SPA.

- **Keycloak**: IAM, users, roles (ADMIN, MANAGER, STAFF)
- **API Gateway**: OAuth2 client, reverse proxy, token forwarding
- **RBAC + ACL**: Role-based + resource-level (ownership, sharing, department)
- **FilePortalFrontend**: React + TypeScript + Vite — dashboard, files, sharing, user management

**Run:**  
1. `docker-compose up -d`  
2. Start `UserDetailService`, `FileService`, `ApiGateway`  
3. `cd FilePortalFrontend && npm install && npm run dev`  
4. Open `http://localhost:3000`

📄 **[Lab 04 README](./lab04-g05-main/README.md)** — Auth model, RBAC/ACL, test users, frontend.

---

## Lab 05 — AI-Powered Document System

**Lab 04** + **event-driven AI**: Kafka, **AIProcessingService**, and **RAG** (semantic search + Q&A).

- **Kafka**: `file-upload.completed` events, **DLQ** after retries
- **AIProcessingService**: Spring AI — summary, tags, sensitivity classification
- **RAG**: pgvector, semantic search, “ask a question” over your documents
- **Rate limiting**, **Outbox**-ready, frontend **AI metadata** and **RAG UI**

**Run:**  
1. Set `OPENAI_API_KEY` (e.g. Groq)  
2. `docker-compose up -d`  
3. Configure Keycloak client for AI worker  
4. Start backend services + `FilePortalFrontend`  
5. Upload files → view AI metadata and use RAG search

📄 **[Lab 05 README](./lab05-g05-main/README.md)** — Quick start, AI config, API, troubleshooting.

---

## Prerequisites (Across All Labs)

- **JDK 21** (required for Lab 03+; Kotlin 2.x)
- **Gradle** (wrapper provided in each lab)
- **Docker & Docker Compose** (Lab 02–05)
- **Node.js 18+** (Lab 04–05, for frontend)

---

## Quick Start by Lab

| Lab | Infrastructure | Backend | Frontend |
|-----|----------------|---------|----------|
| 01 | — | `./gradlew bootRun` (in TusUploaderService) | — |
| 02 | `docker-compose up -d` | `./gradlew bootRun` (in TusUploaderService) | — |
| 03 | `docker compose up -d` | `:UserDetailService:bootRun`, `:FileService:bootRun` | — |
| 04 | `docker-compose up -d` | UserDetail, File, ApiGateway `bootRun` | `FilePortalFrontend`: `npm run dev` |
| 05 | `docker-compose up -d` | + AIProcessingService, Kafka | Same as 04 |

Exact commands and ports are in each lab’s README.

---

## Technology Stack (Summary)

| Layer | Technologies |
|-------|--------------|
| **Backend** | Spring Boot 3.x, Kotlin 2.x, Spring AI (Lab 05) |
| **Data** | PostgreSQL, MinIO, Flyway, pgvector (Lab 05) |
| **Auth** | Keycloak, OAuth2/OIDC (Lab 04–05) |
| **Messaging** | Apache Kafka (Lab 05) |
| **Frontend** | React 18, TypeScript, Vite (Lab 04–05) |
| **Build** | Gradle (Kotlin DSL) |
| **Containers** | Docker, Docker Compose |

---

## Testing

- **Lab 01–02**: Manual flows (browser, `requests.http`, curl) + optional TUS debugger.
- **Lab 03–05**: `./gradlew test`, **JaCoCo** coverage, **Testcontainers** where used.

See each lab’s README for test commands and coverage locations.

---

## License

Developed as part of **Web Applications II** at Politecnico di Torino.  
Use and adaptation allowed for learning and portfolio purposes.

---

## Authors (G05)

- **Shadmehr Rahmati** — s337544  
- **Faridreza Momtaz Zandi** — s339366  
- **Emre Elci** — s346267  
- **Sina Naemi** — s342495  

---

## Related

- [TUS Protocol](https://tus.io)  
- [Spring Boot](https://spring.io/projects/spring-boot)  
- [Keycloak](https://www.keycloak.org/)  
- [Spring AI](https://spring.io/projects/spring-ai)  
