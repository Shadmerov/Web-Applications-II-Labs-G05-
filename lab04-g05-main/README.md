# File Management System - Lab 04

## 1. Architecture Overview

This project is a microservices-based file management system secured with OAuth2/OIDC using Keycloak.

### Components
*   **Keycloak**: Identity and Access Management (IAM) provider. Handles user authentication, role management, and token issuance.
*   **API Gateway**: Spring Cloud Gateway acting as an OAuth2 Client and Reverse Proxy. It handles the login flow (Authorization Code), session management, and forwards authenticated requests (with Bearer tokens) to backend services.
*   **FileService**: Resource Server handling file operations (upload, download, sharing). Enforces RBAC and ACLs. Stores metadata in PostgreSQL and files in MinIO.
*   **UserDetailService**: Resource Server managing user profiles and business data. Enforces RBAC.
*   **FilePortalFrontend**: React + TypeScript SPA. Interacts with the system via the API Gateway.
*   **MinIO**: S3-compatible object storage for files.
*   **PostgreSQL**: Relational database for services and Keycloak.

### Architecture Diagram

```
┌──────────────┐      ┌──────────────┐
│ User Browser │─────▶│ API Gateway  │
└──────────────┘      │ (OAuth2 Cli) │
       │              └──────┬───────┘
       │                     │
       │ (Login)             │ (Proxy + Token)
       ▼                     ▼
┌──────────────┐      ┌──────────────┐
│   Keycloak   │◀────▶│ FileService  │
│    (IAM)     │      │ (Resource)   │
└──────┬───────┘      └──────┬───────┘
       ▲                     │
       │ (Validate)          │ (Store)
       │                     ▼
┌──────┴───────┐      ┌──────────────┐
│ UserDetail   │◀────▶│    MinIO     │
│ Service      │      └──────────────┘
└──────────────┘
       │
       ▼
┌──────────────┐
│  PostgreSQL  │
└──────────────┘
```

## 2. Authorization Model

### 2.1 Role-Based Access Control (RBAC)
We define three primary roles in Keycloak, mapped to authorities in the backend:

| Role | Privileges |
| :--- | :--- |
| **ADMIN** | Global control. Can manage all users, delete any file, and view system statistics. |
| **MANAGER** | Departmental control. Can view and manage files within their assigned department. |
| **STAFF** | Operational level. Can upload personal files, view department files, and access files shared with them. |

**Endpoint Protection:**
*   `GET /api/users`: Restricted to **ADMIN**, **MANAGER**, **STAFF** (List users).
*   `DELETE /api/users/{id}`: Restricted to **ADMIN**.
*   `POST /api/files`: Accessible to all authenticated users.
*   `DELETE /api/files/{id}`: **ADMIN** (any file) or Owner (own file).

### 2.2 Access Control Lists (ACL)
Fine-grained permissions are enforced at the service layer:

*   **Ownership**: A user is the owner of files they upload. They have full control (Read/Write/Delete) over their own files.
*   **Department Visibility**:
    *   **Managers** can view all files belonging to their department.
    *   **Staff** can view files in their department if they are marked as "Department Shared" (business logic implementation).
*   **Explicit Sharing**: A user can share a specific file with another user. This creates a `FileShare` record granting `READ` permission.

### 2.3 RBAC + ACL Integration
The system uses a layered approach:
1.  **Gateway**: Ensures the user is authenticated.
2.  **Controller (RBAC)**: Checks if the user has the general *authority* to perform an action (e.g., "Can I call the delete endpoint?").
3.  **Service (ACL)**: Checks if the user has permission for the *specific resource* (e.g., "Do I own this specific file ID?").

This ensures that while a **STAFF** user has the *capability* to delete files (RBAC), they can only delete *their own* files (ACL).

### 2.4 JWT Structure & Token Propagation
*   **Login**: The user logs in via the Gateway. Keycloak issues an ID Token (for the session) and an Access Token (JWT).
*   **Propagation**: The Gateway attaches the Access Token as an `Authorization: Bearer <token>` header to every request forwarded to `FileService` or `UserDetailService`.
*   **Validation**: Backend services act as **Resource Servers**. They validate the JWT signature against Keycloak's public key (via JWK Set URI) and extract roles from the `realm_access` claim.

### 2.5 Machine-to-Machine Communication
*   **Scenario**: `FileService` needs to know the department of a user to enforce ACLs, but the user's token might not contain up-to-date business info, or the operation might be async.
*   **Pattern**: Client Credentials Flow.
*   **Implementation**: `FileService` authenticates itself to Keycloak using a dedicated `fileservice-client` ID and secret. It receives a technical token (Service Account) to call `UserDetailService`.
*   **Why**: This isolates the service identity from the user identity and allows secure, privileged internal communication.

### 2.6 Frontend Authentication
*   **Login**: The frontend redirects the user to `/oauth2/authorization/gateway-client`. The Gateway handles the handshake with Keycloak.
*   **Session**: The Gateway maintains a `JSESSIONID` cookie. The frontend does not handle raw tokens.
*   **User Info**: The frontend fetches `/api/auth/userinfo` (proxied to Gateway) to get the current user's details and roles for UI adaptation.
*   **Logout**: The frontend calls `/logout`, which triggers the Gateway to invalidate the session and redirect to Keycloak's end-session endpoint.

### Sequence Diagram: File Upload

```
User        Frontend      Gateway      FileService    Keycloak
 │             │             │              │             │
 ├── Click ───▶│             │              │             │
 │             ├── POST ────▶│              │             │
 │             │             ├── Resolve ──▶│             │
 │             │             │   Token      │             │
 │             │             │              │             │
 │             │             ├── POST ─────▶│             │
 │             │             │              ├── Validate ▶│
 │             │             │              │   Token     │
 │             │             │              │             │
 │             │             │              ├── Check ───▶│
 │             │             │              │   RBAC/ACL  │
 │             │             │              │             │
 │             │             │◀── 201 ──────┤             │
 │             │◀── 201 ─────┤              │             │
 │◀── Show ────┤             │              │             │
 │   Success   │             │              │             │
```

## 3. How to Run

### Prerequisites
*   Docker & Docker Compose
*   Java 17+
*   Node.js 18+

### Steps
1.  **Start Infrastructure**:
    ```bash
    docker-compose up -d
    ```
    Wait for Keycloak, Postgres, and MinIO to be healthy.

2.  **Start Backend Services**:
    Open three terminal tabs:
    ```bash
    ./gradlew :UserDetailService:bootRun
    ```
    ```bash
    ./gradlew :FileService:bootRun
    ```
    ```bash
    ./gradlew :ApiGateway:bootRun
    ```

3.  **Start Frontend**:
    ```bash
    cd FilePortalFrontend
    npm install
    npm run dev
    ```

4.  **Access**:
    Open `http://localhost:3000` (or the port shown by Vite).

## 4. Test Credentials

| User | Email | Password | Role | Department |
| :--- | :--- | :--- | :--- | :--- |
| **Admin IT** | `adminuser@mail.com` | `password` | ADMIN | IT |
| **Admin IT** | `admin_it@example.com` | `password` | ADMIN | IT |
| **Manager Sales** | `manager_sales@example.com` | `password` | MANAGER | Sales |
| **Staff Sales** | `staff_sales@example.com` | `password` | STAFF | Sales |
| **Manager Finance** | `manager_finance@example.com` | `password` | MANAGER | Finance |
| **Manager Sales** | `manageruser@mail.com` | `password` | MANAGER | Sales |
| **Staff Finance** | `staff_finance@example.com` | `password` | STAFF | Finance |
| **Staff Sales** | `staffuser@mail.com` | `password` | STAFF | Sales |

## 5. Frontend Features
*   **Role-Based Dashboard**: Adapts view based on Admin/Manager/Staff roles.
*   **File Management**: Upload, Download, Delete files.
*   **Sharing**: Share files with other users via a modal.
*   **User Management**: (Admin only) View, Create, Edit, Delete users.
*   **Profile**: View current user details.

## 6. Testing Strategy

We employ a comprehensive testing strategy covering unit, integration, and security layers.

### 6.1 Backend Service Tests
Each microservice (`FileService`, `UserDetailService`) has its own test suite using **Spring Boot Test** and **MockMvc**.

*   **Unit Tests**: Verify business logic in isolation (Service layer).
*   **Integration Tests**: Verify Controller endpoints, Database interactions (H2/TestContainers), and Exception handling.
*   **Security Tests (RBAC & ACL)**:
    *   **RBAC**: Ensure endpoints are restricted to correct roles (e.g., `DELETE /users` is ADMIN only).
    *   **ACL**: Ensure `FileService` enforces ownership and sharing rules (e.g., Users can only delete their own files).
    *   **Mocking**: We use `@WithMockUser` to simulate authenticated users with specific roles and claims.

### 6.2 API Gateway Tests
The `ApiGateway` is tested to ensure it correctly handles traffic routing and security headers.

*   **Security Redirection**:
    *   **Browser Flow**: Requests with `Accept: text/html` to protected pages redirect to Keycloak (`302 Found`).
    *   **API Flow**: Requests to `/api/**` without a valid session return `401 Unauthorized` (stateless behavior).
*   **Routing**: Verifies that requests are forwarded to the correct downstream services.

### 6.3 End-to-End (E2E) Scenarios
We verify critical user journeys:
1.  **User Management**: Creating, retrieving, and deleting users.
2.  **File Operations**: Uploading, listing, and deleting files.
3.  **Permissions**: Verifying that a user cannot access resources they don't own or haven't been shared with.

### 6.4 Running Tests
To run the full test suite across all services:
```bash
./gradlew test
```
Or for a specific service:
```bash
./gradlew :ApiGateway:test
./gradlew :FileService:test
./gradlew :UserDetailService:test
```
## 7. Known Limitations
*   **Keycloak Sync**: While the system syncs user roles and names from Keycloak to the local database on login, changes made in the local "User Management" UI (e.g., changing a name) are not pushed back to Keycloak.
*   **File Size**: The default maximum file upload size is 1GB (configurable in `application.properties`).
*   **Department Creation**: Departments are currently static strings. A full Department Management feature is planned for future releases.

## 8. Optional Features Implemented
*   **Auto-Provisioning**: Users created in Keycloak are automatically provisioned in the `UserDetailService` database upon their first login.
*   **Role Synchronization**: If a user's role is changed in Keycloak, it is automatically updated in the local database during the next login.
*   **Name Synchronization**: If a user's name is updated in Keycloak, it is reflected in the local database upon login.
*   **Secure M2M Communication**: The `FileService` uses the Client Credentials Flow to securely authenticate itself when requesting user details from `UserDetailService`.