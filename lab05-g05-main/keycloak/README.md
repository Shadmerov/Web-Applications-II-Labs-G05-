# Keycloak Configuration

This directory contains Keycloak realm configuration files.

## Initial Setup

1. Start the services: `docker compose up -d`
2. Access Keycloak Admin Console at http://localhost:9090
3. Login with credentials:
   - Username: `admin`
   - Password: `password`

## Manual Realm Configuration

Follow these steps to configure the `file-management` realm:

### 1. Create Realm
- Click on the realm dropdown (top left, currently "master")
- Click "Create Realm"
- Name: `file-management`
- Click "Create"

### 2. Create Realm Roles
Go to **Realm roles** and create the following roles:
- `admin`
- `manager`
- `staff`

### 3. Create Users
Go to **Users** → **Add user** and create test users:

#### Admin User
- Username: `admin-user`
- Email: `admin@example.com`
- First Name: `Admin`
- Last Name: `User`
- Email Verified: ON
- After creation:
  - Go to **Credentials** tab → Set password: `password` (Temporary: OFF)
  - Go to **Role mappings** → **Assign role** → Filter by realm roles → Select `admin`

#### Manager User
- Username: `manager-user`
- Email: `manager@example.com`
- First Name: `Manager`
- Last Name: `User`
- Email Verified: ON
- After creation:
  - Go to **Credentials** tab → Set password: `password` (Temporary: OFF)
  - Go to **Role mappings** → **Assign role** → Filter by realm roles → Select `manager`

#### Staff User
- Username: `staff-user`
- Email: `staff@example.com`
- First Name: `Staff`
- Last Name: `User`
- Email Verified: ON
- After creation:
  - Go to **Credentials** tab → Set password: `password` (Temporary: OFF)
  - Go to **Role mappings** → **Assign role** → Filter by realm roles → Select `staff`

### 4. Create Gateway Client
Go to **Clients** → **Create client**:

**General Settings:**
- Client type: `OpenID Connect`
- Client ID: `gateway-client`
- Name: `API Gateway Client`
- Click **Next**

**Capability config:**
- Client authentication: **ON** (this makes it confidential)
- Authorization: OFF
- Authentication flow:
  - Standard flow: **ON** (Authorization Code Flow)
  - Direct access grants: OFF
  - Implicit flow: OFF
  - Service accounts roles: OFF (will enable for service account client later)
- Click **Next**

**Login settings:**
- Root URL: `http://localhost:8080`
- Home URL: `http://localhost:8080`
- Valid redirect URIs: `http://localhost:8080/*`
- Valid post logout redirect URIs: `http://localhost:8080/*`
- Web origins: `http://localhost:8080`
- Click **Save**

**Get Client Secret:**
- Go to **Credentials** tab
- Copy the **Client Secret** (you'll need this for gateway configuration)

### 5. Create Service Account Client (for FileService to UserDetailService communication)
Go to **Clients** → **Create client**:

**General Settings:**
- Client type: `OpenID Connect`
- Client ID: `fileservice-client`
- Name: `FileService Service Account`
- Click **Next**

**Capability config:**
- Client authentication: **ON**
- Authorization: OFF
- Authentication flow:
  - Standard flow: OFF
  - Direct access grants: OFF
  - Implicit flow: OFF
  - Service accounts roles: **ON** (Client Credentials Flow)
- Click **Next**

**Login settings:**
- Click **Save**

**Get Client Secret:**
- Go to **Credentials** tab
- Copy the **Client Secret**

**Assign Service Account Roles:**
- Go to **Service account roles** tab
- Click **Assign role**
- Filter by realm roles
- Select `staff` or create a dedicated `service-account` role
- Click **Assign**

### 6. Export Realm Configuration
After configuration, export the realm:

1. Go to **Realm settings** → **Action** (top right) → **Partial export**
2. Check: Export groups and roles, Export clients
3. Click **Export**
4. Save the JSON file in this directory as `realm-export.json`

**Note:** Partial export does NOT include users and their passwords. For a full export including users:
```bash
docker exec -it lab04-keycloak /opt/keycloak/bin/kc.sh export --dir /opt/keycloak/data/import --realm file-management --users realm_file
```

Then copy the file from the container:
```bash
docker cp lab04-keycloak:/opt/keycloak/data/import/file-management-realm.json ./keycloak/realm-export.json
```

### 7. Enable Auto-Import
Once you have `realm-export.json`, uncomment the `--import-realm` line in `docker-compose.yaml` under keycloak service command section.

## Test Credentials

After setup, use these credentials for testing:

| Username | Password | Role | Purpose |
|----------|----------|------|---------|
| admin-user | password | admin | Full system access |
| manager-user | password | manager | Department management |
| staff-user | password | staff | Personal files and shared access |

## Important Endpoints

- Admin Console: http://localhost:9090
- Realm Endpoints: http://localhost:9090/realms/file-management/.well-known/openid-configuration
- Token Endpoint: http://localhost:9090/realms/file-management/protocol/openid-connect/token
- Authorization Endpoint: http://localhost:9090/realms/file-management/protocol/openid-connect/auth

## Troubleshooting

If Keycloak fails to start:
1. Check PostgreSQL is running: `docker compose ps postgres`
2. Check Keycloak logs: `docker compose logs keycloak`
3. Verify database connection: `docker compose exec postgres psql -U keycloak -d keycloak -c '\dt'`
