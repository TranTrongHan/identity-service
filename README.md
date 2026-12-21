# Identity Service

A **Identity & Access Management (IAM)** microservice built with Java Spring Boot, implementing a flexible RBAC system extended with dynamic scope-based permission overrides.

---

## Key Features

- **Multi-tenant Identity** — one service manages auth for multiple applications (POS, CRM, HRM...), each with isolated signing keys, roles, and permissions
- **Extended RBAC with Scope Override** — per-account `+/-` scope allows adding or removing permissions without creating new roles
- **Parent-Child Permission Hierarchy** — assign a parent permission, automatically grant all children (transitive expansion)
- **Dynamic JWT Signing Keys** — per-app HMAC-SHA256 keys; token from App A cannot be used in App B
- **Revocable Refresh Tokens** — refresh token = server-side session UUID (not JWT), enabling force-logout and instant revocation
- **Force Logout** — admin can instantly invalidate all sessions + flag account for client-side detection
- **Brute Force Protection** — progressive lockout with configurable thresholds
- **Database Migrations** — versioned schema with Flyway

---

## Tech Stack

| Concern | Technology |
|---------|-----------|
| Framework | Spring Boot 4.0.9 (Java 21) |
| Security | Spring Security 7 + JJWT 0.12.6 (HMAC-SHA256) |
| Database | PostgreSQL |
| ORM | Spring Data JPA / Hibernate |
| Migration | Flyway |
| Validation | Jakarta Bean Validation |
| API Docs | SpringDoc OpenAPI 3.0.3 (Swagger UI) |
| Build | Maven (single module) |

---

## Architecture

A single Maven project builds the executable Spring Boot JAR. Spring Boot discovers components, entities and repositories below `com.luketran.identity.IdentityApplication`'s package.

For App management, `AdminAppController` calls `AppService`. Its implementation owns the transaction and uses `AppRepository` directly. The controller returns DTOs to keep signing keys and OAuth secrets out of the response.

## Project Structure

```text
identity-service/
+-- pom.xml
+-- src/main/java/com/luketran/identity/
|   +-- IdentityApplication.java
|   +-- controller/         # Admin and common endpoints
|   +-- service/            # Interfaces and impl/ implementations
|   +-- repository/         # Spring Data JPA repositories
|   +-- entity/             # JPA entities using Hantran BaseEntity
|   +-- dto/                # Request and response types
|   +-- config/
|   +-- security/
|   +-- exception/
|   +-- client/
|   +-- converter/
|   +-- enums/
|   +-- helper/
+-- src/main/resources/
|   +-- application.yaml
|   +-- db/migration/       # Flyway V1-V6
+-- src/test/java/
+-- verify-identity.ps1
+-- docs/
```

Business entities use Spring Data repositories. Setup locks its singleton row with JdbcTemplate inside the JPA transaction. Services map results to response DTOs inside the transaction when they need related data. See the [migration plan](docs/REFACTOR_DECISIONS.md).

---

## Database Schema

The [Flyway baseline](src/main/resources/db/migration) targets a fresh PostgreSQL database. Eleven UUID entities extend Hantran `BaseEntity` with creation, update and soft deletion timestamps. Setting keeps its string key. The diagram shows selected columns. See the migrations for audit columns, OAuth state, password resets and the Setup lock.

```
account                    account_auth              account_session
+------------------+       +------------------+      +------------------+
| id (UUID, PK)    |--1:N--| id (UUID, PK)    |     | id (UUID, PK)    |
| name             |       | account_id (FK)  |     | account_id (FK)  |
| avatar_url       |       | field_type (INT) |     | app_id (FK)      |
| secret_key       |       | field_value      |     | expired_at       |
| password         |       | created_at       |     | created_at       |
| token_version    |
| wrong_login_count|       +------------------+      +------------------+
| access_denied_until|
| created_at       |      account_logout
| deleted_at       |      +------------------+
+------------------+      | id (UUID, PK)    |
                          | account_id (FK)  |
                          | created_at       |
app                       +------------------+
+------------------+
| id (UUID, PK)    |      app_access
| code (UNIQUE)    |      +------------------+
| name             |      | id (UUID, PK)    |
| description      |      | account_id (FK)  |
| signing_key(128) |      | app_id (FK)      |
| token_lifetime   |      | role_id (FK)     |
| session_lifetime |      | scope (TEXT)     |
| created_at       |      | created_at       |
| deleted_at       |      | deleted_at       |
+------------------+      +------------------+

app_role                   app_permission             app_role_permission
+------------------+       +------------------+       +------------------+
| id (UUID, PK)    |       | id (UUID, PK)    |       | id (UUID, PK)    |
| app_id (FK)      |       | app_id (FK)      |       | app_id (FK)      |
|                  |       |                  |       | role_id (FK)     |
| code             |       | code             |       | permission_id(FK)|
| name             |       | name             |       +------------------+
| created_at       |       | group_name       |
| deleted_at       |       | description      |       setting
+------------------+       | include_codes(J) |       +------------------+
                           | created_at       |       | code (PK)        |
                           | deleted_at       |       | value            |
                           +------------------+       | description      |
                                                      +------------------+
```

---

## HTTP responses

Hantran Web wraps MVC responses in `meta` and `data`. Successful Setup returns an empty 204.
For example, sending only a password to `POST /Identity/Login/Password` returns HTTP 400.

```json
{
  "meta": {
    "success": false,
    "code": "VALIDATION_ERROR",
    "message": "Request validation failed",
    "timestamp": "2026-12-21T02:00:00Z",
    "status": 400
  },
  "data": [{"field": "username", "message": "Username required"}]
}
```

Business errors carry a code in `meta.code` and `data: null`. For example, invalid credentials return 401 `AUTHENTICATION_FAILED`. Security filter responses still use `success` and `error` for missing credentials (401) and insufficient permissions (403) until step 6.

## API Endpoints (Implemented)

### Public (no auth required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/Identity/Login/Password` | Login with username + password |
| POST | `/Identity/RefreshToken` | Refresh access token using session UUID |

### Authenticated (Bearer token required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/Identity/ForceLogout` | Check if current account is force-logged-out (one-shot) |

### Admin (requires `admin` scope)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/Admin/Account` | Create new account |
| GET | `/Admin/Account` | List accounts (paginated, filterable) |
| GET | `/Admin/Account/{id}` | Get account detail with relations |
| PUT | `/Admin/Account/{id}/Password` | Set/reset password |
| DELETE | `/Admin/Account/{id}` | Soft-delete account |
| PUT | `/Admin/Account/{id}/ForceLogout` | Force logout account |
| GET | `/Admin/Account/{id}/ForceLogout` | Check force-logout status |
| POST | `/Admin/App` | Create new App |
| GET | `/Admin/App/All` | List all apps |
| PUT | `/Admin/App/{id}` | Update App |
| DELETE | `/Admin/App/{id}` | Soft-delete App |
| POST | `/Admin/AppRole` | Create role |
| GET | `/Admin/AppRole/All` | List all roles |
| PUT | `/Admin/AppRole/{id}` | Update role |
| PUT | `/Admin/AppRole/{id}/Permission` | Set permissions for role |
| DELETE | `/Admin/AppRole/{id}` | Soft-delete role |
| POST | `/Admin/AppPermission/Setup` | Bulk setup permissions (declarative sync) |
| GET | `/Admin/AppPermission/All` | List all permissions by app |
| DELETE | `/Admin/AppPermission/{id}` | Soft-delete permission |
| POST | `/Admin/AppAccess` | Grant account access to app |
| PUT | `/Admin/AppAccess/{id}` | Update access (role/scope) |
| GET | `/Admin/AppAccess/{appCode}/{accountId}` | Get access by app + account |
| DELETE | `/Admin/AppAccess/{id}` | Soft-delete access |
| GET | `/AppRole/All` | List all roles |
| GET | `/AppPermission/All` | List all permissions by app |

See [docs/API_IMPLEMENTATION_CHECKLIST.md](docs/API_IMPLEMENTATION_CHECKLIST.md) for full planned API list.

---

## Core Algorithm: Scope Resolution

The scope mechanism extends standard RBAC to support per-account permission overrides:

```
Input:  AppAccess { role: "manager", scope: "+export.data -order.delete" }
        Role "manager" permissions: [order.create, order.view, order.delete, order.report]
        Permission "order.create" includes: [order.view]

Algorithm:
  1. Get role permissions -> {order.create, order.view, order.delete, order.report}
  2. Parse scope string -> positive: {export.data}, negative: {order.delete}
  3. Merge: role_perms + positive = {order.create, order.view, order.delete, order.report, export.data}
  4. Expand parent->children (transitive): order.create -> adds order.view (already present)
  5. Apply negatives: remove order.delete

Output: "order.create order.view order.report export.data"
```

---

## How to Run

### Prerequisites
- Java 21+
- PostgreSQL
- Maven 3.9+

### Quick Start

Use a **new** PostgreSQL database named `identity_v2` on localhost port 5432. Leave the legacy `identity` database untouched. For a fresh installation, run `createdb -h 127.0.0.1 -U postgres identity_v2` once. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` for that database. Flyway shares the application datasource. Clear any separate Flyway overrides before startup.

Install the sibling starter once, then start Identity from the repository root.

```powershell
mvn -f ../hantran-boot-starter/pom.xml -pl "hantran-boot-data,hantran-boot-starter-web,hantran-boot-security" -am install
mvn spring-boot:run
```

### First administrator

Setup is disabled by default and excluded from OpenAPI. On an uninitialized database, set these environment variables in the server process before startup.

| Variable | Value |
| --- | --- |
| `IDENTITY_SETUP_ENABLED` | `true` |
| `IDENTITY_SETUP_SECRET` | A random secret generated locally, for example 32 random bytes encoded as Base64 |
| `IDENTITY_SETUP_EXPIRES_AT` | A short UTC deadline, for example the output of `[DateTime]::UtcNow.AddMinutes(10).ToString("o")` |

Send `POST /Setup/Initialize` over loopback or HTTPS with header `X-Setup-Secret` and JSON fields `username`, `email`, and `password`. Use at least 12 characters and at most 57 UTF-8 bytes for the password. BCrypt also receives a 15-byte per-account secret. A successful request returns 204 with an empty body. Subsequent requests return 403 even after restart. Remove the Setup variables and restart. Log in at `POST /Identity/Login/Password` with the same username and password and `appCode` set to `IDENTITY`.

Public password reset is disabled pending email verification. Administrators can still use `PUT /Admin/Account/{id}/Password`. Keep this development build local until issuer checks for administrative routes are implemented in step 6.

### Access
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html

### Build Commands

```bash
mvn clean package -DskipTests
java -jar target/identity-service-0.0.1-SNAPSHOT.jar
mvn dependency:tree
```

On Windows, run `./verify-identity.ps1` in PowerShell for the full build and HTTP integration tests. The script creates a temporary PostgreSQL cluster, runs `mvn clean verify`, then stops and removes the cluster. Use `-PgBin` to override the PostgreSQL 18 binary directory.


---

## Design Decisions

| Decision | Rationale |
|----------|-----------|
| **Scope override instead of more roles** | Avoids role explosion in systems with 100+ permissions |
| **Dynamic per-app signing key** | Security isolation between tenants. Key rotation per-app. |
| **Refresh token = session UUID (not JWT)** | Server-side revocation. Force-logout deletes session instantly. |
| **Password hash with per-account secret key** | Extra entropy beyond BCrypt salt. Secret key stored alongside account. |
| **Package by layer** | Controllers handle HTTP, services manage transactions and repositories handle persistence. |
| **Flyway over Hibernate ddl-auto** | Production-safe. Versioned, reviewable migrations. |
| **Soft-delete pattern** | Set `deleted_at` timestamp instead of hard delete. Recoverable. |

---

## Project Goals

This project aims to implement a full-featured IAM service. Progress is tracked in [docs/API_IMPLEMENTATION_CHECKLIST.md](docs/API_IMPLEMENTATION_CHECKLIST.md), organized by priority:

- **Level 1 (Core):** Account CRUD, password management, force-logout
- **Level 2 (RBAC Admin):** App, AppRole, AppPermission, AppAccess management
- **Level 3 (Advanced):** OAuth login, reset password, site management
