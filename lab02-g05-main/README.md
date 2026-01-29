[![Review Assignment Due Date](https://classroom.github.com/assets/deadline-readme-button-22041afd0340ce965d47ae6ef1cefeee28c7c493a6346c4f15d667ab976d596c.svg)](https://classroom.github.com/a/PruleB4U)

# TUS Upload Server - Lab02

This is the continuation of [Lab01](https://github.com/polito-WAII-2026/lab01-g05), a resumable file upload server implementing the [TUS protocol](https://tus.io) specification v1.0.0, built with Spring Boot and Kotlin.

## Project Overview

This project implements a TUS-compliant upload server that enables reliable, resumable file uploads over HTTP. Unlike traditional HTTP uploads, TUS allows clients to pause and resume uploads without losing progress, making it ideal for large files and unstable network connections.

## Features

### Core TUS Protocol Implementation
- **OPTIONS**: Capability discovery endpoint
- **POST**: Create new upload resources
- **HEAD**: Query current upload status and offset
- **PATCH**: Upload file chunks incrementally
- **DELETE**: Terminate uploads and clean up resources

### Supported TUS Extensions
1. **creation**: Create upload resources with POST
2. **termination**: Delete/terminate uploads with DELETE
3. **expiration**: Automatic cleanup of stale uploads

### Lab02 Enhancements (New in Lab02)
- **Hybrid Persistence**: PostgreSQL for metadata, MinIO for binary data
- **Spring Data JPA**: Repository pattern for database operations
- **MinIO Integration**: S3-compatible object storage for file chunks and final objects
- **REST CRUD API**: Full file metadata management endpoints
- **Automatic Merge**: Parts are automatically merged when upload completes
- **Checksum Calculation**: SHA-256 checksums for data integrity
- **Structured Logging**: Comprehensive logging with upload IDs, offsets, and durations
- **Docker Compose**: Local development environment with PostgreSQL and MinIO

### Additional Features
- Comprehensive error handling with RFC 7807 Problem Details
- CORS support for web clients
- Concurrent upload protection with database transactions
- Metadata support (filename, content type, etc.)
- Upload size validation and limits
- Offset verification for data integrity
- Health check endpoints
- Detailed structured logging for debugging
- Pagination, sorting, and filtering for file lists
- Soft delete support (uploads marked as DELETED)

## Architecture

### System Architecture & Layering

The system follows a **hybrid persistence strategy** with clear separation of concerns:

```
┌─────────────────────────────────────────────────────────────┐
│                      Client Layer                            │
│  (Web UI, HTTP Client, TUS Client Library)                  │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────────┐
│                  Presentation Layer                          │
│  ┌──────────────────┐  ┌──────────────────┐                │
│  │ UploadController │  │  FileController  │                │
│  │  (TUS Protocol)  │  │   (REST CRUD)    │                │
│  └────────┬─────────┘  └────────┬─────────┘                │
│           │                     │                           │
│  ┌────────▼─────────────────────▼─────────┐                │
│  │     TusExceptionHandler                │                │
│  │   (RFC 7807 Problem Details)           │                │
│  └────────────────────────────────────────┘                │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────────┐
│                    Service Layer                             │
│  ┌──────────────────────────────────────────────────────┐  │
│  │           UploadService                              │  │
│  │  - Orchestrates TUS upload flow                      │  │
│  │  - Manages upload lifecycle                          │  │
│  │  - Handles merge operations                          │  │
│  └──────────────┬───────────────────┬───────────────────┘  │
└─────────────────┼───────────────────┼──────────────────────┘
                  │                   │
┌─────────────────▼───────────────────▼──────────────────────┐
│                  Data Access Layer (DAL)                    │
│  ┌──────────────────┐        ┌──────────────────┐         │
│  │UploadRepository  │        │ StorageService   │         │
│  │  (Spring Data    │        │   (MinIO Client) │         │
│  │   JPA)           │        │                  │         │
│  └────────┬─────────┘        └────────┬─────────┘         │
└───────────┼────────────────────────────┼───────────────────┘
            │                            │
┌───────────▼────────────────────────────▼───────────────────┐
│                    Data Tier                                │
│  ┌──────────────────┐        ┌──────────────────┐         │
│  │   PostgreSQL     │        │      MinIO       │         │
│  │  (Metadata)      │        │   (Binary Data)  │         │
│  │  - Upload status │        │  - File chunks   │         │
│  │  - Offsets       │        │  - Final objects │         │
│  │  - Metadata      │        │                  │         │
│  └──────────────────┘        └──────────────────┘         │
└─────────────────────────────────────────────────────────────┘
```

### Project Structure
```
TusUploaderService/
├── src/main/kotlin/com/
│   ├── TusUploaderServiceApplication.kt  # Main application entry point
│   ├── controller/
│   │   ├── UploadController.kt           # TUS protocol endpoints
│   │   ├── FileController.kt             # REST CRUD endpoints
│   │   └── HealthController.kt           # Health/status endpoints
│   ├── service/
│   │   └── UploadService.kt              # Core business logic
│   ├── storage/
│   │   └── StorageService.kt             # MinIO client wrapper
│   ├── repository/
│   │   └── UploadRepository.kt           # Spring Data JPA repository
│   ├── entity/
│   │   └── Upload.kt                     # JPA entity
│   ├── model/
│   │   └── UploadStatus.kt               # Upload status enum
│   ├── dto/
│   │   ├── FileMetadataDTO.kt            # File metadata DTO
│   │   ├── FileListDTO.kt                # File list DTO
│   │   ├── FileUpdateDTO.kt              # File update DTO
│   │   └── FileListResponseDTO.kt        # Paginated response DTO
│   ├── exception/
│   │   ├── TusExceptions.kt              # Custom exception classes
│   │   └── TusExceptionHandler.kt        # Global exception handler
│   └── config/
│       └── CorsConfig.kt                 # CORS configuration
├── src/main/resources/
│   └── application.properties            # Application configuration
├── compose.yaml                          # Docker Compose configuration
├── build.gradle.kts                      # Gradle build configuration
├── requests.http                         # IntelliJ HTTP Client quick checks
├── test-tus-complete.http                # Full TUS protocol flow (IntelliJ HTTP Client)
├── test-crud-complete.http               # CRUD API happy-path scenarios (IntelliJ HTTP Client)
├── test-error-handling-complete.http     # Negative path & edge cases (IntelliJ HTTP Client)
├── test-chunks/                          # Binary payload fixtures consumed by the HTTP suites
│   ├── chunk_small_*.bin                 # 256B chunks used by CRUD/TUS flows
│   ├── chunk_workflow_*.bin              # Workflow scenario payloads
│   ├── chunk_resume_*.bin                # Resume scenario payloads
│   └── ...                               # Additional integration/partial chunks
├── test-data/                            # Additional chunks for ad-hoc requests (requests.http)
├── generate-test-chunks.ps1              # Utility script to regenerate chunk fixtures
├── verify-docker.ps1                     # Docker health check helper
├── build/                                # Gradle build outputs
└── README.md                             # This file
```

## Getting Started

### Prerequisites
- **JDK 21** or higher
- **Gradle 8.x** or higher
- **Docker Desktop** (for PostgreSQL and MinIO)
- **IntelliJ IDEA** (recommended)

### Installation & Setup

#### 1. Clone the Repository
```bash
git clone <repository-url>
cd TusUploaderService
```

#### 2. Start Docker Compose Services

**On Windows (PowerShell):**
```powershell
cd TusUploaderService
.\verify-docker.ps1
```

**On Linux/Mac:**
```bash
cd TusUploaderService
docker-compose -f compose.yaml up -d
```

This will start:
- **PostgreSQL** on port `5432`
  - Database: `lab02db`
  - Username: `labuser`
  - Password: `labpass`
- **MinIO** on ports `9000` (API) and `9001` (Console)
  - Access Key: `minioadmin`
  - Secret Key: `minioadmin`
  - Console: http://localhost:9001

**Verify services are running:**
```bash
docker ps
```

You should see `lab02-postgres` and `lab02-minio` containers running.

#### 3. Build the Project
```bash
./gradlew build
```
On Windows:
```bash
gradlew.bat build
```

#### 4. Run the Application
```bash
./gradlew bootRun
```
On Windows:
```bash
gradlew.bat bootRun
```

The server will start on `http://localhost:8080`

**Note:** Spring Boot will automatically:
- Connect to PostgreSQL and create the `uploads` table
- Connect to MinIO and create the `uploads` bucket if it doesn't exist

#### 5. Verify It's Running

**Health Check:**
```bash
curl http://localhost:8080/health
```

Expected response:
```json
{
  "status": "up",
  "timestamp": "2025-11-09T...",
  "service": "TusUploaderService",
  "activeUploads": 0
}
```

**Status Check:**
```bash
curl http://localhost:8080/status
```

**MinIO Console:**
- Open http://localhost:9001 in your browser
- Login with `minioadmin` / `minioadmin`
- You should see the `uploads` bucket

#### 6. Stop Services (when done)
```bash
docker-compose -f compose.yaml down
```

Or use the PowerShell script:
```powershell
.\verify-docker.ps1
# Then press Ctrl+C or stop manually
```

## Data Model

### Upload Entity (PostgreSQL)

The `Upload` entity stores metadata about file uploads in the `uploads` table:

| Field | Type | Description |
|-------|------|-------------|
| `id` | UUID | Primary key (auto-generated) |
| `filename` | String | Original filename |
| `contentType` | String | MIME type (e.g., "application/pdf") |
| `size` | Long | Total file size in bytes |
| `status` | UploadStatus | Current status (PENDING, UPLOADING, COMPLETED, FAILED, DELETED) |
| `bucket` | String | MinIO bucket name (default: "uploads") |
| `objectKey` | String | Final object key in MinIO (null until merge) |
| `totalOffset` | Long | Current upload offset (bytes uploaded) |
| `partCount` | Int | Number of chunks uploaded |
| `mergeMode` | String | Merge strategy used (e.g., "MEMORY_CONCAT") |
| `checksum` | String | SHA-256 checksum of final file |
| `metadata` | Map<String, String> | Additional metadata (JSON) |
| `createdAt` | Instant | Upload creation timestamp |
| `updatedAt` | Instant | Last update timestamp |
| `completedAt` | Instant | Completion timestamp (null until complete) |

### Upload Status Lifecycle

```
PENDING → UPLOADING → COMPLETED
    ↓         ↓
  FAILED   DELETED
```

- **PENDING**: Upload created, no chunks uploaded yet
- **UPLOADING**: Chunks are being uploaded
- **COMPLETED**: All chunks uploaded and merged
- **FAILED**: Upload or merge failed
- **DELETED**: Upload was deleted (soft delete)

## Storage Strategy

### MinIO Bucket Structure

All files are stored in the `uploads` bucket with the following structure:

#### Temporary Parts (During Upload)
```
uploads/
└── {uploadId}/
    └── parts/
        ├── 0          # First chunk
        ├── 1          # Second chunk
        ├── 2          # Third chunk
        └── ...
```

**Example:**
```
uploads/d8662269-6339-46a5-912c-111f9a88752e/parts/0
uploads/d8662269-6339-46a5-912c-111f9a88752e/parts/1
uploads/d8662269-6339-46a5-912c-111f9a88752e/parts/2
uploads/d8662269-6339-46a5-912c-111f9a88752e/parts/3
```

#### Final Objects (After Merge)
```
uploads/
└── {yyyy}/
    └── {MM}/
        └── {uploadId}/
            └── {sanitized-filename}
```

**Example:**
```
uploads/2025/11/d8662269-6339-46a5-912c-111f9a88752e/Lab02.pdf
```

### Object Naming Scheme

- **Temporary Parts**: `uploads/{uploadId}/parts/{partIndex}`
  - Used during chunk upload
  - Deleted after successful merge
  - Part index starts at 0

- **Final Objects**: `uploads/{yyyy}/{MM}/{uploadId}/{sanitized-filename}`
  - Organized by year and month for efficient storage
  - Includes upload ID for uniqueness
  - Filename is sanitized (special characters replaced)
  - Persistent storage for completed uploads

### Benefits of This Strategy

1. **Organization**: Files are organized by date for easy management
2. **Isolation**: Each upload has its own directory for parts
3. **Cleanup**: Temporary parts are easily identifiable and deletable
4. **Scalability**: Date-based organization supports large volumes
5. **Uniqueness**: Upload ID ensures no filename conflicts

## Merge Policy

### Strategy: Memory-Based Concatenation

When an upload completes (all chunks uploaded), the system merges the parts into a final object using the following approach:

#### Process

1. **Download All Parts**: All temporary parts are downloaded from MinIO
2. **Concatenate in Memory**: Parts are concatenated in order into a single byte array
3. **Upload Final Object**: The combined file is uploaded to the final location
4. **Calculate Checksum**: SHA-256 checksum is calculated for integrity verification
5. **Update Database**: Upload status is set to `COMPLETED`, object key and checksum are stored
6. **Cleanup**: Temporary parts are deleted from MinIO

#### Why This Approach?

**MinIO `composeObject` Limitation:**
- MinIO's `composeObject` API requires each source part to be **at least 5MB** (except the last)
- Our chunks are typically **256KB**, which is below this threshold
- Using `composeObject` would fail with: `size 262144 must be greater than 5242880`

**Memory Concatenation Benefits:**
- ✅ Works with any chunk size
- ✅ Simple and reliable
- ✅ No MinIO API limitations
- ✅ Guaranteed correct part order

**Trade-offs:**
- ⚠️ **Memory Usage**: Entire file must fit in memory (suitable for files up to ~100MB)
- ⚠️ **Temporary Network I/O**: Parts are downloaded and re-uploaded

**Future Improvements:**
For larger files (>100MB), we could implement:
- MinIO Multipart Upload API (proper multipart upload with 5MB+ parts)
- Streaming merge (read parts sequentially, write to final object)
- Background merge job (async merge for better performance)

#### Merge Mode

The merge mode is stored in the database as `"MEMORY_CONCAT"` to track the strategy used.

## 📡 API Endpoints

### TUS Protocol Endpoints

#### Base URL
```
http://localhost:8080/uploads
```

#### 1. OPTIONS /uploads
**Purpose**: Discover server capabilities

**Request**:
```http
OPTIONS /uploads HTTP/1.1
Host: localhost:8080
Tus-Resumable: 1.0.0
```

**Response Headers**:
```
Tus-Resumable: 1.0.0
Tus-Version: 1.0.0
Tus-Extension: creation,termination,expiration
Tus-Max-Size: 104857600
Access-Control-Allow-Methods: POST,HEAD,PATCH,DELETE,OPTIONS
```

---

#### 2. POST /uploads
**Purpose**: Create new upload resource

**Request**:
```http
POST /uploads HTTP/1.1
Host: localhost:8080
Tus-Resumable: 1.0.0
Upload-Length: 10240
Upload-Metadata: filename dGVzdC50eHQ=
```

**Response**:
```
HTTP/1.1 201 Created
Location: http://localhost:8080/uploads/a1b2c3d4-...
Tus-Resumable: 1.0.0
Upload-Offset: 0
```

---

#### 3. HEAD /uploads/{id}
**Purpose**: Query upload status and current offset

**Request**:
```http
HEAD /uploads/a1b2c3d4-... HTTP/1.1
Host: localhost:8080
Tus-Resumable: 1.0.0
```

**Response**:
```
HTTP/1.1 200 OK
Upload-Offset: 2048
Upload-Length: 10240
Tus-Resumable: 1.0.0
```

---

#### 4. PATCH /uploads/{id}
**Purpose**: Upload a chunk of data

**Request**:
```http
PATCH /uploads/a1b2c3d4-... HTTP/1.1
Host: localhost:8080
Tus-Resumable: 1.0.0
Upload-Offset: 0
Content-Type: application/offset+octet-stream
Content-Length: 1024

[binary data]
```

**Response**:
```
HTTP/1.1 204 No Content
Upload-Offset: 1024
Tus-Resumable: 1.0.0
```

---

#### 5. DELETE /uploads/{id}
**Purpose**: Terminate upload and delete resources

**Request**:
```http
DELETE /uploads/a1b2c3d4-... HTTP/1.1
Host: localhost:8080
Tus-Resumable: 1.0.0
```

**Response**:
```
HTTP/1.1 204 No Content
Tus-Resumable: 1.0.0
```

**Note**: This deletes the upload from both PostgreSQL and MinIO (hard delete).

---

### REST CRUD API Endpoints

#### Base URL
```
http://localhost:8080/api/v1/files
```

#### 1. GET /api/v1/files
**Purpose**: Get paginated list of file metadata

**Query Parameters**:
- `page` (optional): Page number (default: 0)
- `size` (optional): Page size (default: 20)
- `sort` (optional): Sort field and direction (e.g., "createdAt,desc" or "filename,asc")
- `status` (optional): Filter by status (PENDING, UPLOADING, COMPLETED, FAILED)
- `contentType` (optional): Filter by content type (e.g., "application/pdf")

**Request**:
```http
GET /api/v1/files?page=0&size=10&sort=createdAt,desc&status=COMPLETED HTTP/1.1
Host: localhost:8080
Accept: application/json
```

**Response**:
```json
{
  "content": [
    {
      "id": "d8662269-6339-46a5-912c-111f9a88752e",
      "filename": "Lab02.pdf",
      "contentType": "application/pdf",
      "size": 803526,
      "status": "COMPLETED",
      "createdAt": "2025-11-09T15:34:00Z",
      "completedAt": "2025-11-09T15:34:01Z"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

---

#### 2. GET /api/v1/files/{id}
**Purpose**: Get detailed metadata for a specific file

**Request**:
```http
GET /api/v1/files/d8662269-6339-46a5-912c-111f9a88752e HTTP/1.1
Host: localhost:8080
Accept: application/json
```

**Response**:
```json
{
  "id": "d8662269-6339-46a5-912c-111f9a88752e",
  "filename": "Lab02.pdf",
  "contentType": "application/pdf",
  "size": 803526,
  "status": "COMPLETED",
  "createdAt": "2025-11-09T15:34:00Z",
  "updatedAt": "2025-11-09T15:34:01Z",
  "completedAt": "2025-11-09T15:34:01Z",
  "totalOffset": 803526,
  "checksum": "a1b2c3d4e5f6...",
  "mergeMode": "MEMORY_CONCAT",
  "metadata": {
    "filename": "Lab02.pdf"
  }
}
```

**Error Response (404)**:
```json
{
  "type": "about:blank",
  "title": "Upload Not Found",
  "status": 404,
  "detail": "Upload with ID d8662269-6339-46a5-912c-111f9a88752e not found"
}
```

---

#### 3. PATCH /api/v1/files/{id}
**Purpose**: Update file metadata (partial update)

**Request**:
```http
PATCH /api/v1/files/d8662269-6339-46a5-912c-111f9a88752e HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "filename": "updated-filename.pdf",
  "contentType": "application/pdf"
}
```

**Response**:
```json
{
  "id": "d8662269-6339-46a5-912c-111f9a88752e",
  "filename": "updated-filename.pdf",
  "contentType": "application/pdf",
  "size": 803526,
  "status": "COMPLETED",
  "createdAt": "2025-11-09T15:34:00Z",
  "updatedAt": "2025-11-09T15:35:00Z",
  "completedAt": "2025-11-09T15:34:01Z",
  "totalOffset": 803526,
  "checksum": "a1b2c3d4e5f6...",
  "mergeMode": "MEMORY_CONCAT",
  "metadata": {
    "filename": "Lab02.pdf"
  }
}
```

**Note**: Only `filename`, `contentType`, and `metadata` can be updated. Other fields are read-only.

---

#### 4. DELETE /api/v1/files/{id}
**Purpose**: Delete a file (soft delete - marks as DELETED)

**Request**:
```http
DELETE /api/v1/files/d8662269-6339-46a5-912c-111f9a88752e HTTP/1.1
Host: localhost:8080
Accept: application/json
```

**Response**:
```
HTTP/1.1 204 No Content
```

**Note**: This performs a **hard delete** - removes the file from both PostgreSQL and MinIO.

---

#### 5. GET /api/v1/files/{id}/download
**Purpose**: Download the completed file

**Request**:
```http
GET /api/v1/files/d8662269-6339-46a5-912c-111f9a88752e/download HTTP/1.1
Host: localhost:8080
Accept: application/octet-stream
```

**Response**:
```
HTTP/1.1 200 OK
Content-Type: application/pdf
Content-Disposition: attachment; filename="Lab02.pdf"
Content-Length: 803526

[binary file content]
```

**Error Response (400)** - If upload is not completed:
```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Upload is not yet complete"
}
```

---

### Health Check Endpoints

#### GET /health
Returns server health status

**Response**:
```json
{
  "status": "up",
  "timestamp": "2025-10-24T12:00:00Z",
  "service": "TusUploaderService",
  "activeUploads": 3
}
```

#### GET /status
Returns detailed server information

**Response**:
```json
{
  "service": "TUS Upload Server",
  "version": "1.0.0",
  "tusVersion": "1.0.0",
  "extensions": ["creation", "termination", "expiration"],
  "maxUploadSize": 104857600,
  "activeUploads": 3
}
```

## Testing

### 1. Web UI Testing

Before running any automated HTTP Client suites, regenerate the binary fixtures (if you have cleaned the repository or switched machines):

```powershell
cd TusUploaderService
./generate-test-chunks.ps1
```

This script recreates every `.bin` file under `test-chunks/` and `test-data/` that the IntelliJ HTTP requests consume.

1. **Start the application** (see Getting Started section)
2. **Open browser**: http://localhost:8080/index.html
3. **Select a file** (e.g., a PDF or image)
4. **Click "Upload File"**
5. **Watch progress** in real-time
6. **Verify upload completes** successfully

### 2. TUS Protocol Testing

#### Create Upload
```bash
curl -X POST http://localhost:8080/uploads \
  -H "Tus-Resumable: 1.0.0" \
  -H "Upload-Length: 1024" \
  -H "Upload-Metadata: filename dGVzdC50eHQ=" \
  -v
```

#### Check Upload Status
```bash
curl -X HEAD http://localhost:8080/uploads/{upload-id} \
  -H "Tus-Resumable: 1.0.0" \
  -v
```

#### Upload Chunk
```bash
curl -X PATCH http://localhost:8080/uploads/{upload-id} \
  -H "Tus-Resumable: 1.0.0" \
  -H "Upload-Offset: 0" \
  -H "Content-Type: application/offset+octet-stream" \
  --data-binary @chunk.bin \
  -v
```

#### Delete Upload
```bash
curl -X DELETE http://localhost:8080/uploads/{upload-id} \
  -H "Tus-Resumable: 1.0.0" \
  -v
```

### 3. REST CRUD API Testing

#### List Files
```bash
curl http://localhost:8080/api/v1/files?page=0&size=10&sort=createdAt,desc
```

#### Get File Metadata
```bash
curl http://localhost:8080/api/v1/files/{upload-id}
```

#### Update File Metadata
```bash
curl -X PATCH http://localhost:8080/api/v1/files/{upload-id} \
  -H "Content-Type: application/json" \
  -d '{"filename": "new-name.pdf"}'
```

#### Download File
```bash
curl http://localhost:8080/api/v1/files/{upload-id}/download \
  -o downloaded-file.pdf
```

#### Delete File
```bash
curl -X DELETE http://localhost:8080/api/v1/files/{upload-id}
```

### 4. Using HTTP Client Files

Run these with IntelliJ's built‑in HTTP Client (or the `rest-client` VS Code extension):
- `test-tus-complete.http` – Comprehensive TUS protocol scenarios (POST/HEAD/PATCH/DELETE)
- `test-crud-complete.http` – CRUD API happy path + integration flows (depends on `test-chunks/` fixtures)
- `test-error-handling-complete.http` – Negative cases validating RFC 7807 responses
- `requests.http` – Quick smoke checks and smaller sequences that use payloads in `test-data/`

> **Note:** The `.http` suites expect the chunk files generated by `generate-test-chunks.ps1`. If responses reference the wrong payload (e.g., “unsubstituted variable”), re-run the script to recreate the `.bin` files.

### 5. Error Scenarios to Test

#### Missing Tus-Resumable Header
```bash
curl -X POST http://localhost:8080/uploads \
  -H "Upload-Length: 1000"
# Expected: 400 Bad Request
```

#### Unsupported TUS Version
```bash
curl -X POST http://localhost:8080/uploads \
  -H "Tus-Resumable: 2.0.0" \
  -H "Upload-Length: 1000"
# Expected: 412 Precondition Failed
```

#### Offset Mismatch
```bash
# After creating upload with offset 0
curl -X PATCH http://localhost:8080/uploads/{id} \
  -H "Tus-Resumable: 1.0.0" \
  -H "Upload-Offset: 9999" \
  -H "Content-Type: application/offset+octet-stream" \
  -d "data"
# Expected: 409 Conflict
```

#### Upload Too Large
```bash
curl -X POST http://localhost:8080/uploads \
  -H "Tus-Resumable: 1.0.0" \
  -H "Upload-Length: 200000000"
# Expected: 413 Payload Too Large
```

#### File Not Found
```bash
curl http://localhost:8080/api/v1/files/00000000-0000-0000-0000-000000000000
# Expected: 404 Not Found
```

#### Download Incomplete Upload
```bash
curl http://localhost:8080/api/v1/files/{upload-id}/download
# Expected: 400 Bad Request (if upload not completed)
```

## Configuration

### Application Properties

Edit `src/main/resources/application.properties` to customize:

```properties
# Server port
server.port=8080

# Enable Problem Details for RFC 7807 error responses
spring.mvc.problemdetails.enabled=true

# File upload settings
spring.servlet.multipart.enabled=false
spring.servlet.multipart.max-file-size=-1
spring.servlet.multipart.max-request-size=-1

# PostgreSQL Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/lab02db
spring.datasource.username=labuser
spring.datasource.password=labpass
spring.datasource.driver-class-name=org.postgresql.Driver

# JPA/Hibernate Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

# MinIO Configuration
minio.endpoint=http://localhost:9000
minio.access-key=minioadmin
minio.secret-key=minioadmin
minio.bucket=uploads

# TUS Server Configuration
tus.upload.directory=uploads
tus.max-upload-size=104857600
tus.supported-version=1.0.0
tus.supported-extensions=creation,termination,expiration

# Logging
logging.level.com.service=INFO
logging.level.com.storage=INFO
logging.level.com.controller=INFO
logging.level.org.hibernate.SQL=DEBUG
logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
```

### Docker Compose Configuration

The `compose.yaml` file defines two services:

#### PostgreSQL Service
- **Image**: `postgres:15`
- **Database**: `lab02db`
- **Username**: `labuser`
- **Password**: `labpass`
- **Port**: `5432:5432`
- **Volume**: `pg_data` (persistent storage)
- **Health Check**: `pg_isready`

#### MinIO Service
- **Image**: `quay.io/minio/minio:latest`
- **Command**: `server /data --console-address ":9001"`
- **Access Key**: `minioadmin`
- **Secret Key**: `minioadmin`
- **Ports**: `9000:9000` (S3 API), `9001:9001` (Web Console)
- **Volume**: `minio_data` (persistent storage)
- **Health Check**: HTTP health endpoint

## Error Handling

All errors follow RFC 7807 Problem Details format:

```json
{
  "type": "about:blank",
  "title": "Offset Mismatch",
  "status": 409,
  "detail": "Offset mismatch. Expected: 0, Got: 100",
  "expectedOffset": 0,
  "actualOffset": 100
}
```

### HTTP Status Codes

| Status | Reason | TUS Context |
|--------|--------|-------------|
| 200 OK | HEAD request successful | Current offset returned |
| 201 Created | Upload resource created | POST successful |
| 204 No Content | Operation successful, no content | PATCH/DELETE successful |
| 400 Bad Request | Invalid request | Missing headers, invalid data |
| 404 Not Found | Upload not found | Invalid upload ID |
| 409 Conflict | State conflict | Offset mismatch, concurrent upload |
| 410 Gone | Upload terminated | Deleted upload accessed |
| 412 Precondition Failed | Version mismatch | Unsupported TUS version |
| 413 Payload Too Large | Upload exceeds limit | File too large |
| 500 Internal Server Error | Server error | Unexpected error |

## Structured Logging

The application uses structured logging with the following information:

### Key Log Events

#### Upload Creation
```
INFO: Created upload: uploadId={uuid}, filename={name}, size={bytes}, duration={ms}
```

#### Chunk Upload
```
INFO: Appended chunk: uploadId={uuid}, newOffset={bytes}, chunkSize={bytes}, isComplete={bool}, duration={ms}
```

#### Merge Operation
```
INFO: Merging parts: uploadId={uuid}, partCount={count}, bucket={name}, finalKey={key}
INFO: Merge completed: uploadId={uuid}, finalKey={key}, checksum={hash}, duration={ms}
```

#### Errors
```
ERROR: Failed to merge upload parts: uploadId={uuid}, error={message}, cause={cause}
```

### Log Format

All logs include:
- **uploadId**: Unique identifier for tracking
- **offsets**: Current upload progress
- **durations**: Operation performance metrics
- **file information**: Filename, size, content type
- **status**: Upload status changes

## Error Handling

All errors follow **RFC 7807 Problem Details** format:

```json
{
  "type": "about:blank",
  "title": "Offset Mismatch",
  "status": 409,
  "detail": "Offset mismatch. Expected: 0, Got: 100",
  "expectedOffset": 0,
  "actualOffset": 100
}
```

### Exception Handling

The `TusExceptionHandler` maps domain exceptions to HTTP status codes:

| Exception | HTTP Status | Description |
|-----------|-------------|-------------|
| `UploadNotFoundException` | 404 | Upload ID not found |
| `OffsetMismatchException` | 409 | Upload offset doesn't match |
| `UploadTooLargeException` | 413 | File exceeds maximum size |
| `UploadCompleteException` | 400 | Upload already completed |
| `UnsupportedVersionException` | 412 | Unsupported TUS version |
| `MissingHeaderException` | 400 | Required header missing |
| `InvalidContentTypeException` | 400 | Invalid Content-Type header |
| `DataAccessException` | 500 | Database error |
| `RuntimeException` | 500 | Storage or other runtime error |

### HTTP Status Codes

| Status | Reason | TUS Context |
|--------|--------|-------------|
| 200 OK | HEAD request successful | Current offset returned |
| 201 Created | Upload resource created | POST successful |
| 204 No Content | Operation successful | PATCH/DELETE successful |
| 400 Bad Request | Invalid request | Missing headers, invalid data |
| 404 Not Found | Upload not found | Invalid upload ID |
| 409 Conflict | State conflict | Offset mismatch, concurrent upload |
| 410 Gone | Upload terminated | Deleted upload accessed |
| 412 Precondition Failed | Version mismatch | Unsupported TUS version |
| 413 Payload Too Large | Upload exceeds limit | File too large |
| 500 Internal Server Error | Server error | Unexpected error |

## Database Schema

### Uploads Table

```sql
CREATE TABLE uploads (
    id UUID PRIMARY KEY,
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(255),
    size BIGINT NOT NULL,
    status VARCHAR(255) NOT NULL CHECK (status IN ('PENDING', 'UPLOADING', 'COMPLETED', 'FAILED', 'DELETED')),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP,
    bucket VARCHAR(255) NOT NULL,
    object_key VARCHAR(255),
    total_offset BIGINT NOT NULL,
    part_count INTEGER NOT NULL,
    merge_mode VARCHAR(255),
    checksum VARCHAR(255),
    metadata TEXT
);
```

### Indexes

- Primary key on `id`
- Check constraint on `status` enum values

## Performance Considerations

### Memory Usage
- Merge operation loads all parts into memory
- Suitable for files up to ~100MB
- For larger files, consider streaming merge or MinIO multipart upload

### Database Transactions
- Each chunk upload is committed separately
- Merge operation uses `REQUIRES_NEW` transaction to prevent rollback
- Optimistic locking prevents concurrent modifications

### MinIO Operations
- Parts are stored temporarily during upload
- Final objects are organized by date for efficient retrieval
- Cleanup happens after successful merge

## Troubleshooting

### Issue: Upload Fails with 500 Error

**Check:**
1. Docker containers are running: `docker ps`
2. Database is accessible: `docker exec lab02-postgres psql -U labuser -d lab02db -c "SELECT 1;"`
3. MinIO is accessible: http://localhost:9001
4. Application logs for detailed error messages

### Issue: Merge Fails

**Possible Causes:**
1. Parts don't exist in MinIO
2. Memory limit exceeded (very large files)
3. Network issues with MinIO

**Solution:**
- Check MinIO console for parts
- Check application logs for specific error
- Verify file size is within memory limits

### Issue: Database Connection Failed

**Check:**
1. PostgreSQL container is running
2. Connection string in `application.properties`
3. Database credentials are correct
4. Port 5432 is not blocked

### Issue: MinIO Connection Failed

**Check:**
1. MinIO container is running
2. MinIO endpoint in `application.properties`
3. Access key and secret key are correct
4. Ports 9000 and 9001 are accessible

## Previous Work

This project continues from [Lab01](https://github.com/polito-WAII-2026/lab01-g05), which implemented the basic TUS protocol functionality with in-memory storage.

## Lab02 Improvements

### What's New in Lab02

1. **Persistent Storage**: PostgreSQL for metadata, MinIO for binary data
2. **Database Integration**: Spring Data JPA with repository pattern
3. **Object Storage**: MinIO S3-compatible storage for file chunks
4. **REST API**: Full CRUD endpoints for file metadata management
5. **Automatic Merge**: Parts are merged when upload completes
6. **Checksum Verification**: SHA-256 checksums for data integrity
7. **Docker Compose**: Local development environment
8. **Structured Logging**: Comprehensive logging with key metrics
9. **Error Handling**: RFC 7807 Problem Details for all errors
10. **Pagination & Filtering**: Advanced query capabilities for file lists

## G05 Team

Group: G05
Members:
- Shadmehr Rahmati - s337544
- Faridreza Momtaz Zandi - s339366
- Emre Elci - s346267
- Sina Naemi - s342495

## License

This project is part of the Web Applications II course at Politecnico di Torino.
