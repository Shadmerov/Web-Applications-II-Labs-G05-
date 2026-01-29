# Lab03 – G05: Microservices-based File Management System

This repository implements a multi-service backend system for file management with versioning, sharing, and user management capabilities.

## Overview

The system consists of two Spring Boot microservices:

- **FileService** (Port 8080): Handles TUS-compliant file uploads, file versioning, MinIO object storage, and file sharing operations.
- **UserDetailService** (Port 8081): Manages business user metadata with CRUD operations, consumed by FileService for ownership and sharing validation.

## Prerequisites

- **Java 21** (JDK) - Download from [Adoptium](https://adoptium.net/) or [Oracle](https://www.oracle.com/java/technologies/downloads/#java21)
  - **Important**: If you have Java 25 or other versions installed, you MUST set `JAVA_HOME` to point to Java 21 specifically
  - Kotlin 2.1.0 does not support Java 25 yet
- **Docker Desktop** (for PostgreSQL and MinIO)
- **Gradle** (optional - wrapper included)

**Setting JAVA_HOME on Windows:**
```powershell
# Check current Java version
java -version

# Set JAVA_HOME temporarily (for current PowerShell session)
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.x.x-hotspot"

# Or set permanently via:
# System Properties > Advanced > Environment Variables > System Variables > New
# Variable name: JAVA_HOME
# Variable value: C:\Program Files\Eclipse Adoptium\jdk-21.x.x-hotspot
```

## Project Layout

```
lab03-g05/
├── docker-compose.yaml        # PostgreSQL + MinIO infrastructure
├── init-db.sql                # Database initialization script
├── gradlew | gradlew.bat      # Shared Gradle wrapper
├── settings.gradle.kts        # Multi-module configuration
├── build.gradle.kts           # Root build configuration
├── FileService/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── kotlin/        # Service implementation
│       │   └── resources/      # Config, migrations, static files
│       └── test/              # Unit, integration, E2E tests
└── UserDetailService/
    ├── build.gradle.kts
    └── src/
        ├── main/
        │   ├── kotlin/        # Service implementation
        │   └── resources/     # Config, migrations
        └── test/              # Test suite
```

## Running the Stack

### 1. Start Infrastructure

From the repository root:

```bash
docker compose up -d
```

This starts:
- **PostgreSQL** on port 5432 with separate databases (`filedb`, `userdb`)
- **MinIO** on ports 9000 (API) and 9001 (Console)

The `init-db.sql` script automatically provisions databases and users on first startup.

**MinIO Console**: http://localhost:9001 (credentials: `minioadmin` / `minioadmin`)

### 2. Start UserDetailService

```bash
./gradlew :UserDetailService:bootRun
```

**Swagger UI**: http://localhost:8081/swagger-ui.html

Create at least one user and note its UUID for FileService configuration.

### 3. Start FileService

FileService no longer requires a pre-configured default owner ID. The UI allows you to create or select a user and use that user as the owner for uploads and versioning.




Start the service:

```bash
./gradlew :FileService:bootRun
```

**Swagger UI**: http://localhost:8080/swagger-ui.html

### Running Tests

```bash
# Run all tests
./gradlew test

# Generate coverage report
./gradlew jacocoTestReport

# View coverage (HTML report)
# FileService: FileService/build/reports/jacoco/test/html/index.html
# UserDetailService: UserDetailService/build/reports/jacoco/test/html/index.html
```

## Architecture and Module Interactions

### System Architecture

```
┌─────────────────┐         ┌─────────────────┐
│  FileService    │─────────▶│ UserDetailService│
│  (Port 8080)    │  REST   │  (Port 8081)     │
└────────┬────────┘         └─────────────────┘
         │
         ├───▶ PostgreSQL (filedb)
         │
         └───▶ MinIO (Object Storage)
```

### Service Responsibilities

**UserDetailService:**
- Manages business user information (name, email, organization, role, quotas)
- Provides REST API for user CRUD operations
- Validates user existence for FileService sharing operations
- Independent of authentication (future IAM integration)

**FileService:**
- Implements TUS protocol for resumable file uploads
- Manages file versioning (immutable snapshots)
- Handles file sharing with permission levels (READ/WRITE)
- Stores metadata in PostgreSQL, binary data in MinIO
- Queries UserDetailService to validate users before sharing

### Inter-Service Communication

FileService communicates with UserDetailService via REST using `UserServiceClient`:
- Before creating a file share, FileService calls `GET /api/v1/users/{id}` to verify the user exists
- Uses simple HTTP client (no authentication in this lab)
- Future labs will replace this with IAM-based authorization

## Data Model Description

### Core Entities and Relationships

The system uses three main entities to separate concerns:

#### 1. Upload (Transient)
- **Purpose**: Temporary state during TUS upload sessions
- **Lifecycle**: Created on `POST /uploads`, deleted after upload completes
- **Fields**: `id`, `filename`, `contentType`, `size`, `status`, `objectKey`, `fileId` (nullable)
- **Relationship**: Optional link to `File` when uploading a new version

#### 2. File (Persistent - Logical Identity)
- **Purpose**: Represents the logical identity of a resource that persists across versions
- **Lifecycle**: Created when first upload completes, persists indefinitely
- **Fields**: `id` (UUID), `ownerId` (UUID), `currentVersion` (reference), `createdAt`, `updatedAt`
- **Relationships**:
  - One-to-One: `currentVersion` → `FileVersion` (latest version)
  - One-to-Many: `File` → `FileVersion[]` (version history)
  - One-to-Many: `File` → `FileShare[]` (sharing relationships)

#### 3. FileVersion (Persistent - Immutable Snapshot)
- **Purpose**: Immutable snapshot of file metadata at a specific revision
- **Lifecycle**: Created when upload completes, never modified
- **Fields**: `id`, `file` (FK), `versionNumber`, `filename`, `contentType`, `size`, `checksum`, `objectKey`, `bucket`, `uploadedAt`
- **Relationships**:
  - Many-to-One: `FileVersion` → `File` (belongs to one file)
- **Constraints**: Unique `(file_id, version_number)` to prevent duplicates

#### 4. FileShare (Persistent - Sharing Relationship)
- **Purpose**: Associates files with users and permission levels
- **Fields**: `id`, `file` (FK), `sharedWithUserId` (UUID), `permission` (READ/WRITE), `createdAt`, `updatedAt`
- **Relationships**:
  - Many-to-One: `FileShare` → `File` (many shares per file)
- **Constraints**: Unique `(file_id, shared_with_user_id)` to prevent duplicate shares

### Entity Evolution Through Upload Lifecycle

#### Case 1: First Upload (New File)

1. **POST /uploads** → Creates `Upload` entity with `status=PENDING`, `fileId=null`
2. **PATCH /uploads/{id}** → Uploads chunks, updates `totalOffset`, stores in MinIO
3. **On completion**:
   - Creates new `File` entity with `ownerId`, `currentVersion=null`
   - Creates first `FileVersion` (version 1) linked to the `File`
   - Updates `File.currentVersion` to point to the new `FileVersion`
   - Generates versioned MinIO key: `uploads/{fileId}/v1/{filename}`
   - Deletes `Upload` entity (cleanup)

#### Case 2: New Version of Existing File

1. **POST /api/v1/files/{fileId}/versions** → Creates `Upload` entity with `fileId` set
2. **PATCH /uploads/{uploadId}** → Uploads chunks as usual
3. **On completion**:
   - Retrieves existing `File` by `fileId`
   - Calculates next version number (max existing + 1)
   - Creates new `FileVersion` with incremented version number
   - Updates `File.currentVersion` atomically
   - Generates versioned MinIO key: `uploads/{fileId}/v{n}/{filename}`
   - Deletes `Upload` entity

### Data Separation Principles

- **Transient vs Persistent**: `Upload` is temporary, `File` and `FileVersion` are permanent
- **Logical vs Physical**: `File` represents identity, `FileVersion` represents content
- **Metadata vs Binary**: Metadata in PostgreSQL, binary data in MinIO
- **Immutable Versions**: `FileVersion` records are never modified, only new ones created

## File Sharing and User Management Interactions

### Sharing Workflow

1. **User requests share**: `POST /api/v1/files/{fileId}/shares`
   ```json
   {
     "userId": "uuid-of-target-user",
     "permission": "READ" // or "WRITE"
   }
   ```

2. **FileService validates**:
   - Verifies file exists (local database)
   - Calls UserDetailService: `GET /api/v1/users/{userId}` to verify user exists
   - If user not found → returns 400 error

3. **Create or update share**:
   - Checks if share already exists for this file-user pair
   - If exists → updates permission
   - If new → creates `FileShare` record

4. **Query shares**:
   - `GET /api/v1/files/{fileId}/shares` → all shares for a file
   - `GET /api/v1/files/shared-with/{userId}` → all files shared with a user

### User Management Flow

1. **Create user** (UserDetailService):
   - `POST /api/v1/users` with user details
   - Validates email uniqueness
   - Returns created user with UUID

2. **FileService uses user**:
   - Sets `File.ownerId` when creating files
   - Validates `sharedWithUserId` before creating shares
   - All user references are UUIDs (no direct database joins)

## File Creation and Version Creation Flow

### Step-by-Step: Creating a New File

```
1. Client → POST /uploads
   Headers: 
     - Tus-Resumable: 1.0.0
     - Upload-Length: 1024
     - Upload-Metadata: filename dGVzdC5wZGY=
   
   Response: 201 Created
   Headers:
     - Location: /uploads/{uploadId}
     - Upload-Offset: 0

2. Client → PATCH /uploads/{uploadId}
   Headers:
     - Content-Type: application/offset+octet-stream
     - Upload-Offset: 0
   Body: [binary chunks]
   
   Response: 204 No Content
   Headers:
     - Upload-Offset: 1024

3. [Upload completes when offset == length]
   System automatically:
   a. Creates File entity
   b. Creates FileVersion (v1)
   c. Links File.currentVersion → FileVersion
   d. Stores in MinIO: uploads/{fileId}/v1/test.pdf
   e. Deletes Upload entity

4. Client → GET /api/v1/files/{fileId}
   Response: File metadata with current version info
```

### Step-by-Step: Creating a New Version

```
1. Client → POST /api/v1/files/{fileId}/versions
   Headers:
     - Tus-Resumable: 1.0.0
     - Upload-Length: 2048
     - Upload-Metadata: filename dXBkYXRlZC5wZGY=
   
   Response: 201 Created
   Headers:
     - Location: /uploads/{uploadId}
     - Upload-Offset: 0

2. Client → PATCH /uploads/{uploadId}
   [Upload chunks as before]

3. [Upload completes]
   System automatically:
   a. Retrieves File by fileId
   b. Queries max version number (e.g., 3)
   c. Creates FileVersion (v4) with next number
   d. Updates File.currentVersion → new FileVersion
   e. Stores in MinIO: uploads/{fileId}/v4/updated.pdf
   f. Deletes Upload entity

4. Client → GET /api/v1/files/{fileId}/versions
   Response: List of all versions [v1, v2, v3, v4]
```

## Testing Strategy

### Test Types and Coverage

#### 1. Unit Tests
- **Purpose**: Test isolated business logic without infrastructure
- **Tools**: JUnit 5, Mockito
- **Coverage**: Service layer methods, validation logic, business rules
- **Examples**:
  - `UserServiceTest`: User creation, update, deletion with mocked repository
  - `FileShareServiceTest`: Share creation, permission updates, user validation

#### 2. Integration Tests
- **Purpose**: Test interaction with real database (PostgreSQL)
- **Tools**: JUnit 5, Spring Data JPA Test, Testcontainers (optional)
- **Coverage**: Repository layer, entity relationships, transactions
- **Examples**:
  - `UserIntegrationTest`: Full CRUD with real database
  - `FileShareIntegrationTest`: Share operations with file relationships

#### 3. End-to-End Tests
- **Purpose**: Test complete workflows across network boundaries
- **Tools**: JUnit 5, TestRestTemplate, Testcontainers
- **Coverage**: REST API endpoints, inter-service communication, full workflows
- **Examples**:
  - `UserE2ETest`: Complete user lifecycle via REST API
  - File upload → version creation → sharing workflow

### Testcontainers Configuration

Tests use Testcontainers to provide isolated PostgreSQL instances:
- Each test class gets a fresh database
- No interference between test runs
- Reproducible test environment

### Coverage Report Summary

Run tests and generate coverage:

```bash
ii "FileService\build\reports\tests\test\index.html"  
ii "UserDetailService\build\reports\tests\test\index.html"
```

Coverage reports are generated in:
- `FileService/build/reports/jacoco/test/html/index.html`
- `UserDetailService/build/reports/jacoco/test/html/index.html`

**Target Coverage**: ≥70% for all modules

**Current Coverage Areas**:
- ✅ Service layer business logic
- ✅ Repository layer data access
- ✅ Controller layer request handling
- ✅ Entity relationships and constraints
- ✅ Error handling and validation

## API Documentation

All services expose OpenAPI/Swagger documentation:

- **FileService**: http://localhost:8080/swagger-ui.html
- **UserDetailService**: http://localhost:8081/swagger-ui.html

All endpoints include:
- Operation summaries and descriptions
- Request/response schemas
- Error response documentation
- Example requests

## Optional Features Implemented

None at this time. Future enhancements could include:
- Soft deletion and restoration
- Automatic preview generation
- Audit trail logging
- Advanced search with filters

## Database Schema Management

### Flyway Migrations

Both services use Flyway for schema versioning:

**FileService Migrations**:
- `V1__Create_uploads_table.sql`: Creates `files`, `file_versions`, and `uploads` tables
- `V2__Create_file_shares_table.sql`: Creates `file_shares` table

**UserDetailService Migrations**:
- `V1__Create_users_table.sql`: Creates `users` table

Migrations run automatically on application startup. Schema is versioned and reproducible.

## Logging and Error Management

### Structured Logging

Important business events are logged with structured data:
- File/version creation and deletion
- User creation and updates
- Share operations
- Upload progress and completion

### Error Handling

Centralized exception handling via `@RestControllerAdvice`:
- **Problem Details format** (RFC 7807) for consistent error responses
- Clear error messages with context
- Appropriate HTTP status codes

Example error response:
```json
{
  "type": "about:blank",
  "title": "File Not Found",
  "status": 404,
  "detail": "File with ID abc-123 not found",
  "instance": "/api/v1/files/abc-123"
}
```

## Development Notes

### Stopping Services

Press `Ctrl+C` in the terminal where services are running, or:

```bash
# Stop Gradle daemon
./gradlew --stop

# Stop Docker containers
docker compose down
```

### Database Permissions

If you encounter "permission denied for schema public" errors:
1. Stop containers: `docker compose down -v`
2. Restart: `docker compose up -d`
3. Or manually fix: See `fix-permissions.sh` script

### Troubleshooting

**Java version issues**: Ensure `JAVA_HOME` points to Java 21
**Port conflicts**: Check if ports 8080, 8081, 5432, 9000, 9001 are available
**Docker issues**: Ensure Docker Desktop is running

## G05 Team

Group: G05
Members:
- Shadmehr Rahmati - s337544
- Faridreza Momtaz Zandi - s339366
- Emre Elci - s346267
- Sina Naemi - s342495

## License

This project is part of a university laboratory assignment.
