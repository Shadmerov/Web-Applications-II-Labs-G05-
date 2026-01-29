# TUS Upload Server - Lab01

A resumable file upload server implementing the [TUS protocol](https://tus.io) specification v1.0.0, built with Spring Boot and Kotlin.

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

### Additional Features
- Comprehensive error handling with RFC 7807 Problem Details
- CORS support for web clients
- Concurrent upload protection with locks
- Metadata support (filename, content type, etc.)
- Upload size validation and limits
- Offset verification for data integrity
- Health check endpoints
- Detailed logging for debugging

## Architecture

### Project Structure
```
TusUploaderService/
├── src/main/kotlin/com/webapp/tus/
│   ├── TusUploaderServiceApplication.kt  # Main application entry point
│   ├── controller/
│   │   ├── UploadController.kt           # TUS protocol endpoints
│   │   └── HealthController.kt           # Health/status endpoints
│   ├── service/
│   │   └── UploadService.kt              # Core business logic
│   ├── model/
│   │   └── UploadInfo.kt                 # Upload metadata model
│   ├── exception/
│   │   ├── TusExceptions.kt              # Custom exception classes
│   │   └── TusExceptionHandler.kt        # Global exception handler
│   └── config/
│       └── CorsConfig.kt                 # CORS configuration
├── src/main/resources/
│   └── application.properties            # Application configuration
├── uploads/                              # Upload storage directory
├── build.gradle.kts                      # Gradle build configuration
└── README.md                             # This file
```

### Design Decisions

#### 1. Controller vs Service Layer Separation
- **Controller Layer**: Handles HTTP-specific concerns (headers, validation, request/response mapping)
- **Service Layer**: Contains business logic (file I/O, offset management, metadata handling)
- **Rationale**: Clear separation of concerns, easier testing, better maintainability

#### 2. In-Memory Metadata Storage
- Uses `ConcurrentHashMap` for upload metadata
- **Pros**: Fast access, simple implementation
- **Cons**: Lost on server restart
- **Production Alternative**: Use Redis, PostgreSQL, or other persistent storage

#### 3. File-Based Upload Storage
- Each upload creates a separate file identified by UUID
- Chunks are appended using `StandardOpenOption.APPEND`
- **Rationale**: Simple, reliable, OS-managed file operations

#### 4. Concurrency Control
- `ReentrantLock` per upload prevents concurrent modifications
- **Rationale**: Ensures data integrity during simultaneous chunk uploads

#### 5. Exception Handling Strategy
- Custom exception hierarchy extending `TusException`
- Global exception handler maps to appropriate HTTP status codes
- RFC 7807 Problem Details for structured error responses
- **Rationale**: Consistent error handling, clear contract for clients

## Getting Started

### Prerequisites
- JDK 21 or higher
- Gradle 8.x 
- IntelliJ IDEA 

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/polito-WAII-2026/lab01-g05.git
   cd TusUploaderService
   ```

2. **Build the project**
   ```bash
   ./gradlew build
   ```

3. **Run the application**
   ```bash
   ./gradlew bootRun
   ```

   The server will start on `http://localhost:8080`

4. **Verify it's running**
   ```bash
   curl http://localhost:8080/health
   ```

   Expected response:
   ```json
   {
     "status": "up",
     "timestamp": "2025-10-24T...",
     "service": "TusUploaderService",
     "activeUploads": 0
   }
   ```

## 📡 API Endpoints

### Base URL
```
http://localhost:8080/uploads
```

### TUS Protocol Endpoints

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

**Upload-Metadata Format**:
- Base64-encoded key-value pairs
- Format: `key1 base64value1,key2 base64value2`
- Example: `filename dGVzdC50eHQ=` (filename=test.txt)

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

**Important**:
- `Upload-Offset` must match server's current offset
- `Content-Type` must be `application/offset+octet-stream`
- Offset mismatch returns `409 Conflict`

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

### Use Web Client

* Open browser: http://localhost:8080/index.html

* Select a file
* Click "Upload File"
* Watch progress in real-time
### Using TUS Debugger Client

1. Download and install the tus-debugger application
2. Launch the application
3. Configure server URL: `http://localhost:8080/uploads`
4. Use the GUI to:
   - Select a file
   - Start upload
   - Observe step-by-step HTTP exchanges
   - Pause/resume uploads
   - View headers and responses

### Error Scenarios to Test

1. **Missing Tus-Resumable header**
   ```bash
   curl -X POST http://localhost:8080/uploads \
     -H "Upload-Length: 1000"
   # Expected: 400 Bad Request
   ```

2. **Unsupported version**
   ```bash
   curl -X POST http://localhost:8080/uploads \
     -H "Tus-Resumable: 2.0.0" \
     -H "Upload-Length: 1000"
   # Expected: 412 Precondition Failed
   ```

3. **Offset mismatch**
   ```bash
   # After creating upload with offset 0
   curl -X PATCH http://localhost:8080/uploads/{id} \
     -H "Tus-Resumable: 1.0.0" \
     -H "Upload-Offset: 9999" \
     -H "Content-Type: application/offset+octet-stream" \
     -d "data"
   # Expected: 409 Conflict
   ```

4. **Invalid content type**
   ```bash
   curl -X PATCH http://localhost:8080/uploads/{id} \
     -H "Tus-Resumable: 1.0.0" \
     -H "Upload-Offset: 0" \
     -H "Content-Type: application/json" \
     -d '{"data": "test"}'
   # Expected: 400 Bad Request
   ```

##  Configuration

Edit `application.properties` to customize:

```properties
# Server port
server.port=8080

# Upload storage directory
tus.upload.directory=uploads

# Maximum upload size (100MB)
tus.max-upload-size=104857600

# Supported TUS version
tus.supported-version=1.0.0

# Supported extensions
tus.supported-extensions=creation,termination,expiration

# Logging level
logging.level.com.webapp.tus=DEBUG
```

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

## G05 Team

Group: G05
Members:
- Shadmehr Rahmati - s337544
- Faridreza Momtaz Zandi - s339366
- Emre Elci - s346267
- Sina Naemi - s342495