# Quickstart: Hospital Patient Registration System

**Feature**: 001-patient-registration
**Date**: 2026-02-07

## Prerequisites

Before starting development, ensure you have the following installed:

| Tool | Version | Installation |
|------|---------|--------------|
| Java JDK | 21+ | [Adoptium](https://adoptium.net/) or `brew install openjdk@21` |
| Node.js | 20+ LTS | [nodejs.org](https://nodejs.org/) or `brew install node@20` |
| PostgreSQL | 15+ | `brew install postgresql@15` or Docker |
| Docker | Latest | [docker.com](https://www.docker.com/) (optional, for containerized DB) |
| Git | Latest | `brew install git` |
| OPA | 0.60+ | `brew install opa` or Docker (for policy enforcement) |

## Quick Start (Recommended)

Use the unified operational scripts for standardized startup and shutdown:

### Start the System

```bash
# Start all services (PostgreSQL, OPA, Backend, Frontend)
./start.sh
```

**What start.sh does:**
1. Starts PostgreSQL and OPA via Docker Compose
2. Waits for services to be ready
3. Loads OPA policies
4. Starts Spring Boot backend
5. Starts React frontend

**Service URLs after startup:**
- Frontend: http://localhost:3096
- Backend API: http://localhost:8096
- OPA: http://localhost:8181

### Stop the System

```bash
# Stop all services gracefully
./stop.sh
```

---

## Manual Setup (Alternative)

### 1. Clone and Navigate

```bash
git clone <repository-url>
cd patient_registration_system
git checkout 001-patient-registration
```

### 2. Database Setup

**Option A: Using Docker (Recommended)**

```bash
docker run -d \
  --name patient-reg-db \
  -e POSTGRES_DB=patient_registration \
  -e POSTGRES_USER=hospital_app \
  -e POSTGRES_PASSWORD=dev_password_123 \
  -p 5434:5432 \
  postgres:15
```

**Option B: Local PostgreSQL**

```bash
# Create database and user
psql -U postgres << EOF
CREATE DATABASE patient_registration;
CREATE USER hospital_app WITH PASSWORD 'dev_password_123';
GRANT ALL PRIVILEGES ON DATABASE patient_registration TO hospital_app;
EOF
```

### 3. OPA (Open Policy Agent) Setup

The system uses OPA for catalog-driven policy enforcement across all tiers.

**Option A: Using Docker (Recommended)**

```bash
# Create policy bundle directory
mkdir -p opa/policies

# Copy Rego policy files
cp specs/001-patient-registration/contracts/policies/*.rego opa/policies/

# Start OPA server with policies
docker run -d \
  --name patient-reg-opa \
  -v $(pwd)/opa/policies:/policies \
  -p 8181:8181 \
  openpolicyagent/opa:latest \
  run --server \
  --addr :8181 \
  --bundle /policies \
  --log-level info
```

**Option B: Local OPA Binary**

```bash
# Install OPA
brew install opa

# Start OPA server
opa run --server \
  --addr :8181 \
  --bundle specs/001-patient-registration/contracts/policies/ \
  --log-level info
```

**Verify OPA is Running**

```bash
# Health check
curl http://localhost:8181/health

# Expected response:
# {}

# Test RBAC policy
curl -X POST http://localhost:8181/v1/data/rbac/decision \
  -H "Content-Type: application/json" \
  -d '{
    "input": {
      "user": {"id": "U001", "role": "FRONT_DESK", "authenticated": true},
      "resource": "patients",
      "action": "create"
    }
  }'

# Expected: {"result": {"allowed": true, ...}}
```

**OPA Policy Files**

| Policy File | Package | Purpose |
|-------------|---------|---------|
| authz.rego | api | API gateway authorization |
| rbac.rego | rbac | Role-based access control |
| catalog.rego | catalog | Dataset access control |
| field_governance.rego | field | Field-level filtering |
| purpose_access.rego | purpose | Purpose-based access |
| obligations.rego | obligations | Obligation enforcement |

### 4. Backend Setup

```bash
cd backend

# Copy environment template
cp .env.example .env

# Edit .env with your database and OPA credentials
# DATABASE_URL=jdbc:postgresql://localhost:5432/patient_registration
# DATABASE_USERNAME=hospital_app
# DATABASE_PASSWORD=dev_password_123
# JWT_SECRET=your-256-bit-secret-key-here
# OPA_URL=http://localhost:8181

# Build and run
./mvnw spring-boot:run
```

Backend will start at `http://localhost:8096`

### 5. Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Copy environment template
cp .env.example .env.local

# Edit .env.local
# VITE_API_URL=http://localhost:8096/api

# Start development server
npm run dev
```

Frontend will start at `http://localhost:3096`

## Verification Steps

### 1. Health Check

```bash
# Backend health
curl http://localhost:8096/actuator/health

# Expected response:
# {"status":"UP"}
```

### 2. API Documentation

Open `http://localhost:8096/api/swagger-ui.html` to view interactive API docs.

**OpenAPI Endpoints:**

- Swagger UI: `http://localhost:8096/api/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8096/api/v3/api-docs`
- OpenAPI YAML: `http://localhost:8096/api/v3/api-docs.yaml`

### 3. Login Test

```bash
# Login with default admin user
curl -X POST http://localhost:8096/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}'

# Expected response:
# {"token": "eyJ...", "expiresIn": 900, "user": {...}}
```

### 4. Create Patient Test

```bash
TOKEN="<token-from-login>"

curl -X POST http://localhost:8096/api/patients \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "fullName": "John Doe",
    "dateOfBirth": "1990-05-15",
    "phone": "555-123-4567"
  }'

# Expected response:
# {"id": "...", "patientId": "PAT-xxx", "fullName": "John Doe", ...}
```

### 5. Frontend Access

1. Open `http://localhost:3096` in browser
2. Login with `admin` / `admin123`
3. You should see the dashboard

## Development Workflow

### Running Tests

**Backend:**

```bash
cd backend
./mvnw test                    # Unit tests
./mvnw verify                  # All tests including integration
./mvnw test -Dtest=*Controller # Contract tests only
```

**Frontend:**

```bash
cd frontend
npm test                       # Run Jest tests
npm run test:coverage          # With coverage report
```

### Code Formatting

**Backend:**

```bash
./mvnw spotless:apply          # Format Java code
```

**Frontend:**

```bash
npm run lint                   # ESLint check
npm run lint:fix               # Auto-fix issues
npm run format                 # Prettier format
```

### Database Migrations

```bash
cd backend

# Apply pending migrations
./mvnw flyway:migrate

# View migration status
./mvnw flyway:info

# Create new migration
# Add file: src/main/resources/db/migration/V{N}__description.sql
```

## Project Structure

```text
patient_registration_system/
├── backend/
│   ├── src/main/java/com/hospital/registration/
│   │   ├── config/           # Spring configuration
│   │   ├── controller/       # REST endpoints
│   │   ├── service/          # Business logic
│   │   ├── repository/       # Data access
│   │   ├── model/            # JPA entities
│   │   ├── dto/              # Request/Response DTOs
│   │   ├── security/         # Auth & policy
│   │   └── exception/        # Error handling
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/     # Flyway scripts
│   └── src/test/java/
│       ├── controller/       # Contract tests
│       ├── service/          # Unit tests
│       └── integration/      # Integration tests
│
├── frontend/
│   ├── src/
│   │   ├── components/       # React components
│   │   ├── pages/            # Route pages
│   │   ├── services/         # API client
│   │   ├── hooks/            # Custom hooks
│   │   ├── context/          # React context
│   │   └── types/            # TypeScript types
│   └── tests/
│
├── opa/
│   └── policies/             # Runtime policy bundle
│
└── specs/001-patient-registration/
    ├── spec.md               # Feature specification
    ├── plan.md               # Implementation plan
    ├── research.md           # Technology decisions
    ├── data-model.md         # Database schema
    ├── contracts/
    │   ├── openapi.yaml      # API contracts
    │   └── policies/         # OPA Rego policies
    │       ├── authz.rego
    │       ├── rbac.rego
    │       ├── catalog.rego
    │       ├── field_governance.rego
    │       └── purpose_access.rego
    └── quickstart.md         # This file
```

## Common Issues

### Port Already in Use

```bash
# Find and kill process on port 8080
lsof -i :8096
kill -9 <PID>

# Or change port in application.yml
server:
  port: 8097
```

### Database Connection Failed

1. Verify PostgreSQL is running: `pg_isready`
2. Check credentials in `.env`
3. Ensure database exists: `psql -l | grep patient_registration`

### Frontend Proxy Issues

If API calls fail from frontend, verify:
1. Backend is running on port 8096
2. `VITE_API_URL` is set correctly in `.env.local`
3. CORS is configured in backend `SecurityConfig`

### Migration Failures

```bash
# Check migration status
./mvnw flyway:info

# Repair if needed (use with caution)
./mvnw flyway:repair
```

### OPA Connection Issues

```bash
# Check if OPA is running
curl http://localhost:8181/health

# View OPA logs
docker logs patient-reg-opa

# Restart OPA with verbose logging
docker restart patient-reg-opa

# Test policy evaluation manually
curl -X POST http://localhost:8181/v1/data/api/allow_request \
  -H "Content-Type: application/json" \
  -d '{"input": {"user": {"authenticated": true, "role": "ADMIN"}, "method": "GET", "path": "/api/patients"}}'
```

### Policy Evaluation Failures

If policies return unexpected results:
1. Verify policy files are loaded: `curl http://localhost:8181/v1/policies`
2. Check input format matches policy expectations
3. Use OPA REPL for debugging: `opa run -b specs/001-patient-registration/contracts/policies/`

## Environment Variables

### Backend (.env)

| Variable | Description | Default |
|----------|-------------|---------|
| DATABASE_URL | JDBC connection string | jdbc:postgresql://localhost:5432/patient_registration |
| DATABASE_USERNAME | DB username | hospital_app |
| DATABASE_PASSWORD | DB password | (required) |
| JWT_SECRET | 256-bit secret for JWT | (required) |
| JWT_EXPIRATION | Token expiry in seconds | 900 |
| LOG_LEVEL | Logging level | INFO |
| OPA_URL | OPA server URL | http://localhost:8181 |
| OPA_POLICY_PATH | Policy bundle path | /v1/data |

### Frontend (.env.local)

| Variable | Description | Default |
|----------|-------------|---------|
| VITE_API_URL | Backend API base URL | http://localhost:8096/api |

## Authorization Testing

### Testing PEP-2: API Authorization

Test that unauthorized actions are blocked:

```bash
# Login as FRONT_DESK user
TOKEN=$(curl -s -X POST http://localhost:8096/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "frontdesk", "password": "frontdesk123"}' | jq -r '.token')

# Attempt to DELETE a patient (should be denied - 403)
curl -X DELETE http://localhost:8096/api/patients/123 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Access-Purpose: REGISTRATION"

# Expected: 403 Forbidden
# {"error":{"code":"AUTHORIZATION_ERROR","message":"User with role FRONT_DESK is not permitted to DELETE on patients"}}

# CREATE a patient (should be allowed)
curl -X POST http://localhost:8096/api/patients \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -H "X-Access-Purpose: REGISTRATION" \
  -d '{"fullName": "Test Patient", "dateOfBirth": "1990-01-01", "phone": "555-123-4567"}'

# Expected: 201 Created with patient data
```

### Testing PEP-3: Field-Level Filtering

Test that sensitive fields are masked based on purpose:

```bash
# Login as NURSE with BILLING purpose (limited field visibility)
TOKEN=$(curl -s -X POST http://localhost:8096/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "nurse", "password": "nurse123"}' | jq -r '.token')

# Get patients with BILLING purpose
curl http://localhost:8096/api/patients \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Access-Purpose: BILLING"

# Expected: Sensitive fields masked
# {"patients": [{"id": "...", "patientId": "PAT-xxx", "fullName": "***", "dateOfBirth": "****-**-**", "phone": "***-***-****"}]}

# Get patients with TREATMENT purpose (more fields visible)
curl http://localhost:8096/api/patients \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Access-Purpose: TREATMENT"

# Expected: More fields visible
# {"patients": [{"id": "...", "patientId": "PAT-xxx", "fullName": "John Doe", "dateOfBirth": "1990-05-15", "phone": "555-123-4567"}]}
```

### Testing PEP-4: Obligation Enforcement

Test that emergency access requires justification:

```bash
# Attempt emergency access without justification
curl http://localhost:8096/api/patients/123 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Access-Purpose: EMERGENCY"

# Expected: 428 Precondition Required
# {"error":{"code":"OBLIGATION_NOT_SATISFIED","message":"Emergency access requires justification (minimum 10 characters)","unsatisfied":["OBL-001"]}}

# Emergency access WITH justification
curl http://localhost:8096/api/patients/123 \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Access-Purpose: EMERGENCY" \
  -H "X-Emergency-Justification: Patient cardiac arrest in ER - immediate access required"

# Expected: 200 OK with patient data (all fields visible)
```

### Testing Role Permissions Matrix

| Test Case | User | Action | Expected Result |
|-----------|------|--------|-----------------|
| FRONT_DESK creates patient | frontdesk | POST /patients | 201 Created |
| FRONT_DESK deletes patient | frontdesk | DELETE /patients/123 | 403 Forbidden |
| NURSE views patients | nurse | GET /patients | 200 OK |
| NURSE creates patient | nurse | POST /patients | 403 Forbidden |
| DOCTOR updates visit | doctor | PUT /visits/123 | 200 OK |
| ADMIN deletes patient | admin | DELETE /patients/123 | 200 OK |

### OPA Policy Test Commands

```bash
# Test RBAC policy directly in OPA
opa eval -b opa/policies/ -i - 'data.rbac.can_access' << EOF
{
  "user": {"id": "U001", "role": "FRONT_DESK"},
  "resource": "patients",
  "action": "create"
}
EOF

# Test field visibility policy
opa eval -b opa/policies/ -i - 'data.field.visible_fields' << EOF
{
  "user": {"id": "U001", "role": "NURSE"},
  "purpose": "BILLING",
  "dataset_id": "DS-001"
}
EOF

# Run all OPA tests
opa test opa/policies/ -v
```

## Next Steps

After setup is complete:

1. Review [spec.md](./spec.md) for feature requirements
2. Review [data-model.md](./data-model.md) for database schema
3. Review [contracts/openapi.yaml](./contracts/openapi.yaml) for API contracts
4. Run `/speckit.tasks` to generate implementation tasks
