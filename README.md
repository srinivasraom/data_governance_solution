# Hospital Patient Registration System

> A catalog-driven policy enforcement system for healthcare patient management

## Table of Contents

- [Overview](#overview)
- [Data Governance & Zero Trust Principles](#data-governance--zero-trust-principles)
- [Features](#features)
- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Quick Start](#quick-start)
- [API Reference](#api-reference)
- [Data Model](#data-model)
- [Policy Enforcement](#policy-enforcement)
- [Authentication & Authorization](#authentication--authorization)
- [Configuration](#configuration)

---

## Overview

This Hospital Patient Registration System implements **catalog-driven policy enforcement** using Open Policy Agent (OPA). It provides a secure, compliant platform for managing patient registrations, visits, and healthcare data access with fine-grained authorization controls.

### Key Capabilities

- **Patient Management**: Register, search, update, and manage patient records
- **Visit Tracking**: Schedule and track patient visits with doctor assignments
- **Role-Based Access Control (RBAC)**: Multi-role support with granular permissions
- **Purpose-Based Access**: Data access tied to declared purpose (Registration, Treatment, Billing)
- **Policy Enforcement**: Real-time authorization via Open Policy Agent
- **Audit Logging**: Complete trail of all data access and modifications
- **HIPAA Compliance**: Built-in controls for healthcare data protection

### Authorization Problems Solved

This system addresses two critical security gaps that exist when users are authenticated but not properly authorized:

#### Problem 1: Authenticated User Doing Unauthorized Activity

**The Problem**: A logged-in user (e.g., FRONT_DESK staff) could potentially perform actions they shouldn't (e.g., deleting patient records) because authentication alone doesn't restrict actions.

**The Solution**: Multi-layer Policy Enforcement Points (PEPs)

The first diagram below illustrates the security gap: without authorization, any authenticated user can access any endpoint. The second diagram shows how PEP-2 (`PolicyEnforcementFilter`) intercepts every request and queries OPA to verify the user's role permits the requested action, blocking unauthorized operations with a 403 response.

```mermaid
flowchart LR
    subgraph "Without Authorization"
        A1[Authenticated User] --> B1[Any API Endpoint] --> C1[Success - Security Gap!]
    end
```

```mermaid
flowchart LR
    subgraph "With PEP-2: API Authorization"
        A2[Authenticated User] --> B2[PolicyEnforcementFilter]
        B2 --> C2{OPA Policy Check}
        C2 -->|Role Allowed| D2[Success]
        C2 -->|Role Denied| E2[403 Forbidden]
    end
```

| Role | Can CREATE patients | Can DELETE patients | Can UPDATE visits |
|------|---------------------|---------------------|-------------------|
| FRONT_DESK | YES | NO | NO |
| NURSE | NO | NO | YES |
| DOCTOR | NO | NO | YES |
| ADMIN | YES | YES | YES |

**Implementation**:
- **API Layer**: `PolicyEnforcementFilter.java` intercepts every request and queries OPA
- **UI Layer**: `PolicyContext.tsx` hides buttons/actions the user cannot perform

#### Problem 2: Authenticated User Viewing Unauthorized Data

**The Problem**: A logged-in user could view sensitive patient data (SSN, full address, medical notes) that they don't need for their job function.

**The Solution**: Purpose-Based Field Filtering

The first diagram below shows the privacy risk: without field filtering, every user sees all patient fields regardless of their job function. The second diagram demonstrates how PEP-3 (`FieldFilteringAspect`) inspects the declared access purpose and dynamically masks sensitive fields in the API response, ensuring each user only sees the data they need.

```mermaid
flowchart LR
    subgraph "Without Field Filtering"
        A3[Any User] --> B3[GET /patients] --> C3[All Fields Visible - Privacy Risk!]
    end
```

```mermaid
flowchart LR
    subgraph "With PEP-3: Field Filtering"
        A4[User + Purpose] --> B4[GET /patients]
        B4 --> C4[FieldFilteringAspect]
        C4 --> D4{Check Purpose}
        D4 -->|REGISTRATION| E4[All Fields]
        D4 -->|BILLING| F4[Name + Address Only]
        D4 -->|TREATMENT| G4[Clinical Fields]
    end
```

| Field | REGISTRATION | TREATMENT | BILLING |
|-------|--------------|-----------|---------|
| full_name | VISIBLE | VISIBLE | MASKED (***) |
| date_of_birth | VISIBLE | VISIBLE | MASKED |
| phone | VISIBLE | VISIBLE | MASKED |
| email | VISIBLE | MASKED | VISIBLE |
| address | VISIBLE | MASKED | VISIBLE |
| medical_notes | MASKED | VISIBLE | MASKED |

**Implementation**:
- **API Layer**: `FieldFilteringAspect.java` masks sensitive fields in responses
- **UI Layer**: `PolicyContext.canViewField()` controls field visibility in forms

#### Complete Solution Architecture

The diagram below shows the end-to-end request flow through all four Policy Enforcement Points. Each request passes sequentially through JWT authentication (PEP-1), API authorization (PEP-2), obligation enforcement (PEP-4), and field filtering (PEP-3) before reaching the user. PEP-2 solves Problem 1 by blocking unauthorized actions, while PEP-3 solves Problem 2 by masking unauthorized data fields in the response.

```mermaid
flowchart TB
    subgraph "Request Flow"
        REQ[User Request] --> PEP1[PEP-1: JWT Auth]
        PEP1 --> PEP2[PEP-2: API Authorization]
        PEP2 --> SVC[Business Logic]
        SVC --> PEP4[PEP-4: Obligations]
        PEP4 --> DB[(Database)]
        DB --> PEP3[PEP-3: Field Filtering]
        PEP3 --> RESP[Filtered Response]
    end

    subgraph "Problems Solved"
        PEP2 -.->|Blocks unauthorized actions| P1[Problem 1 Solved]
        PEP3 -.->|Masks unauthorized data| P2[Problem 2 Solved]
    end

    style P1 fill:#27ae60,color:#fff
    style P2 fill:#27ae60,color:#fff
```

---

## Data Governance & Zero Trust Principles

This system implements comprehensive **Data Governance** and **Zero Trust Architecture** principles specifically designed for healthcare data protection and HIPAA compliance.

### Zero Trust Architecture

Zero Trust operates on the principle: **"Never trust, always verify."** Every access request is fully authenticated, authorized, and encrypted before granting access.

The diagram below maps the three core Zero Trust principles to their concrete implementations in this system. Each principle is realized through specific components that enforce security at every layer of the request lifecycle.

```mermaid
flowchart TB
    subgraph "Zero Trust Principles Implemented"
        direction TB
        ZT1[Verify Explicitly]
        ZT2[Least Privilege Access]
        ZT3[Assume Breach]
    end

    subgraph "Implementation in This System"
        direction TB
        I1[Every API call validates JWT + OPA policy]
        I2[Role + Purpose determines minimum access]
        I3[Complete audit trail + field masking]
    end

    ZT1 --> I1
    ZT2 --> I2
    ZT3 --> I3

    style ZT1 fill:#e74c3c,color:#fff
    style ZT2 fill:#f39c12,color:#fff
    style ZT3 fill:#9b59b6,color:#fff
```

#### Zero Trust Principles Mapping

| Zero Trust Principle | Implementation | Component |
|---------------------|----------------|-----------|
| **Verify Explicitly** | Every request authenticated via JWT, authorized via OPA | `JwtAuthenticationFilter`, `PolicyEnforcementFilter` |
| **Least Privilege** | Users only access data needed for their declared purpose | `FieldFilteringAspect`, Purpose-based policies |
| **Assume Breach** | All actions logged, sensitive data masked, emergency access audited | `AuditLoggingAspect`, Field masking |
| **Micro-segmentation** | Dataset-level access control (DS-001 to DS-006) | OPA Catalog policies |
| **Device/Context Awareness** | Purpose header required, emergency justification tracked | `X-Access-Purpose`, `X-Emergency-Justification` |

### Data Governance Framework

The system implements a **Catalog-Driven Data Governance** model where all data access is controlled through a centralized policy catalog.

The diagram below shows how the four governance layers (Classification, Policies, Purpose Limitation, and Audit) map directly to catalog-driven implementations. Each layer builds on the previous to create a comprehensive governance framework.

```mermaid
flowchart LR
    subgraph "Data Governance Layers"
        direction TB
        L1[Data Classification]
        L2[Access Policies]
        L3[Purpose Limitation]
        L4[Audit & Compliance]
    end

    subgraph "Catalog Implementation"
        direction TB
        C1[Dataset Catalog - DS-001 to DS-006]
        C2[Role Permissions Matrix]
        C3[Purpose-Field Visibility Rules]
        C4[Immutable Audit Logs]
    end

    L1 --> C1
    L2 --> C2
    L3 --> C3
    L4 --> C4

    style L1 fill:#3498db,color:#fff
    style L2 fill:#27ae60,color:#fff
    style L3 fill:#e67e22,color:#fff
    style L4 fill:#8e44ad,color:#fff
```

#### Data Classification (Dataset Catalog)

| Dataset ID | Name | Sensitivity | Description |
|------------|------|-------------|-------------|
| DS-001 | Patient Demographics | HIGH | PII including SSN, DOB, contact info |
| DS-002 | Visit Records | HIGH | Clinical visit data, doctor assignments |
| DS-003 | User Accounts | CRITICAL | System user credentials and roles |
| DS-004 | Departments | LOW | Hospital department reference data |
| DS-005 | Doctors | MEDIUM | Healthcare provider information |
| DS-006 | Audit Logs | CRITICAL | Immutable compliance records |

#### Purpose Limitation Principle

Data access is strictly limited to the declared purpose, implementing the **data minimization** principle.

The diagram below illustrates how each declared purpose maps to a specific subset of data visibility. For example, a REGISTRATION purpose grants full PII access for patient intake, while BILLING only reveals financial-related fields and masks clinical data.

```mermaid
flowchart TB
    subgraph "Purpose-Based Access Control"
        P1[REGISTRATION Purpose]
        P2[TREATMENT Purpose]
        P3[BILLING Purpose]
        P4[EMERGENCY Purpose]
    end

    subgraph "Data Visibility"
        D1[Full PII Access]
        D2[Clinical Data Focus]
        D3[Financial Data Focus]
        D4[Full Access + Audit]
    end

    P1 -->|"Front Desk needs"| D1
    P2 -->|"Clinical staff needs"| D2
    P3 -->|"Billing staff needs"| D3
    P4 -->|"Emergency override"| D4

    style P4 fill:#e74c3c,color:#fff
```

| Purpose | Allowed Fields | Masked Fields | Use Case |
|---------|---------------|---------------|----------|
| REGISTRATION | name, dob, phone, email, address, ssn | medical_notes | New patient intake |
| TREATMENT | name, dob, medical_notes, allergies | ssn, billing_info | Clinical care |
| BILLING | name, address, insurance_id | ssn, medical_notes | Invoice processing |
| EMERGENCY | ALL fields | None (full access) | Life-threatening situations |

### Governance Controls Implementation

#### 1. Policy Enforcement Points (PEPs)

Four distinct enforcement points ensure defense-in-depth:

| PEP | Location | Governance Function |
|-----|----------|---------------------|
| PEP-1 | JWT Filter | **Identity Verification** - Validates user identity claims |
| PEP-2 | API Gateway | **Access Control** - Enforces role-resource-action policies |
| PEP-3 | Response Filter | **Data Minimization** - Masks fields based on purpose |
| PEP-4 | Business Logic | **Obligation Enforcement** - Applies consent and regulatory rules |

#### 2. Separation of Duties

The diagram below shows how the four system roles are each limited to specific capabilities, enforcing separation of duties. No single role has full access to all operations -- for example, FRONT_DESK can create patients but cannot view medical notes or delete records.

```mermaid
flowchart LR
    subgraph "Role Separation"
        FD[FRONT_DESK]
        NR[NURSE]
        DR[DOCTOR]
        AD[ADMIN]
    end

    subgraph "Capabilities"
        C1[Create Patients]
        C2[Update Visits]
        C3[View Medical Notes]
        C4[Delete Records]
        C5[Access Audit Logs]
    end

    FD --> C1
    NR --> C2
    DR --> C2
    DR --> C3
    AD --> C1
    AD --> C4
    AD --> C5

    style AD fill:#e74c3c,color:#fff
    style DR fill:#3498db,color:#fff
```

#### 3. Audit & Accountability

Every data access is logged with:

| Audit Field | Description | Governance Purpose |
|-------------|-------------|-------------------|
| `user_id` | Who accessed the data | Identity accountability |
| `action` | What operation was performed | Action tracking |
| `resource` | Which data was accessed | Data lineage |
| `purpose` | Why access was requested | Purpose limitation proof |
| `timestamp` | When access occurred | Temporal tracking |
| `decision` | Allow/Deny result | Compliance evidence |
| `fields_accessed` | Specific fields returned | Data minimization proof |

### HIPAA Compliance Mapping

| HIPAA Requirement | Implementation |
|-------------------|----------------|
| **Access Controls (§164.312(a))** | Role-based access via OPA policies |
| **Audit Controls (§164.312(b))** | Comprehensive audit logging with AuditLoggingAspect |
| **Integrity Controls (§164.312(c))** | JWT validation, database constraints |
| **Transmission Security (§164.312(e))** | HTTPS enforcement, encrypted tokens |
| **Minimum Necessary (§164.502(b))** | Purpose-based field filtering |
| **Authorization (§164.508)** | Consent obligations via PEP-4 |

### Zero Trust Security Model

The diagram below contrasts the traditional perimeter-based security model (where everything inside the network is trusted) with the Zero Trust model implemented in this system. In the Zero Trust approach, every single request -- even from internal users -- must be authenticated, authorized via OPA, logged, and granted only minimal access.

```mermaid
flowchart TB
    subgraph "Traditional Perimeter Security"
        direction LR
        T1[Firewall] --> T2[Internal Network = Trusted]
        T2 --> T3[Full Access]
    end

    subgraph "Zero Trust Model - This System"
        direction LR
        Z1[Every Request] --> Z2[Authenticate]
        Z2 --> Z3[Authorize via OPA]
        Z3 --> Z4[Log & Monitor]
        Z4 --> Z5[Minimal Access]
    end

    style T2 fill:#e74c3c,color:#fff
    style Z3 fill:#27ae60,color:#fff
    style Z5 fill:#27ae60,color:#fff
```

### Key Governance Achievements

| Achievement | Metric | Implementation |
|-------------|--------|----------------|
| **100% Request Authorization** | Every API call policy-checked | PolicyEnforcementFilter |
| **Purpose-Bound Access** | 4 distinct purposes enforced | X-Access-Purpose header |
| **Field-Level Security** | 15+ fields with visibility rules | FieldFilteringAspect |
| **Complete Audit Trail** | 100% of actions logged | AuditLoggingAspect |
| **Emergency Override** | Justified access with audit | Emergency purpose + justification |
| **Real-time Policy Updates** | No deployment needed | OPA hot-reload policies |

---

## Features

The following table summarizes the core features of the system. Each feature is designed around healthcare compliance requirements and the principle of least privilege.

| Feature | Description |
|---------|-------------|
| Multi-Role Support | Front Desk, Nurse, Doctor, Admin roles |
| Purpose Declaration | Required justification for data access |
| Field-Level Filtering | Data visibility based on role and purpose |
| Emergency Access | Override mechanism with mandatory justification |
| Real-time Policy Evaluation | Sub-second authorization decisions |
| Comprehensive Audit Trail | Every action logged with context |

---

## Architecture

### System Architecture

The diagram below shows the four-tier architecture of the system. The React frontend communicates with the Spring Boot API over HTTP with JWT tokens. The API layer includes both JWT validation and a policy enforcement filter that queries OPA before processing any request. OPA evaluates authorization, catalog, and RBAC policies written in Rego. The data layer is backed by PostgreSQL.

```mermaid
graph TB
    subgraph "Client Layer"
        FE[React Frontend<br/>Port 3096]
    end

    subgraph "API Layer"
        API[Spring Boot API<br/>Port 8096]
        JWT[JWT Filter]
        PEF[Policy Enforcement Filter]
    end

    subgraph "Policy Engine"
        OPA[Open Policy Agent<br/>Port 8181]
        AUTHZ[authz.rego]
        CATALOG[catalog.rego]
        RBAC[rbac.rego]
    end

    subgraph "Data Layer"
        PG[(PostgreSQL<br/>Port 5434)]
    end

    FE -->|HTTP + JWT| API
    API --> JWT
    JWT --> PEF
    PEF -->|Policy Query| OPA
    OPA --> AUTHZ
    OPA --> CATALOG
    OPA --> RBAC
    API --> PG
```

### Component Overview

| Component | Port | Description |
|-----------|------|-------------|
| React Frontend | 3096 | User interface built with React 18 + TypeScript |
| Spring Boot API | 8096 | RESTful backend with Spring Security |
| PostgreSQL | 5434 | Primary data store |
| Open Policy Agent | 8181 | Policy decision engine |

---

## Technology Stack

The system uses a modern Java/React stack with external policy management through OPA. Each technology was chosen to support enterprise healthcare requirements: strong typing, proven frameworks, and externalized authorization.

### Backend

- **Java 17** - Language runtime
- **Spring Boot 3.2.2** - Application framework
- **Spring Security 6.2** - Authentication & authorization
- **Spring Data JPA** - Data access layer
- **Hibernate 6.4** - ORM
- **PostgreSQL 15** - Database
- **JJWT 0.12.5** - JWT token handling
- **SpringDoc OpenAPI 2.3.0** - API documentation

### Frontend
- **React 18** - UI library
- **TypeScript** - Type-safe JavaScript
- **Vite** - Build tool
- **TailwindCSS** - Styling
- **Axios** - HTTP client
- **React Router DOM** - Routing
- **React Query** - Server state management

### Infrastructure
- **Docker & Docker Compose** - Containerization
- **Open Policy Agent (OPA)** - Policy engine
- **Rego** - Policy language

---

## Quick Start

### Prerequisites

- Docker Desktop
- Java 17+
- Node.js 18+
- Maven 3.9+

### Starting the System

```bash
# Clone and navigate to project
cd patient_registration_system

# Start all services
./start.sh
```

The script will start:
1. PostgreSQL (port 5434)
2. OPA (port 8181)
3. Spring Boot backend (port 8096)
4. React frontend (port 3096)

### Access Points

| Service | URL |
|---------|-----|
| Frontend | `http://localhost:3096` |
| Backend API | `http://localhost:8096/api` |
| API Docs | `http://localhost:8096/api/docs.html` |
| OPA | `http://localhost:8181` |

### Default Credentials

```
Username: admin
Password: admin123
```

### Stopping the System

```bash
./stop.sh
```

---

## API Reference

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/auth/login` | Authenticate user |
| GET | `/auth/me` | Get current user info |
| POST | `/auth/logout` | Logout user |

### Patients

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/patients` | Search/list patients |
| GET | `/patients/{id}` | Get patient by ID |
| POST | `/patients` | Create new patient |
| PUT | `/patients/{id}` | Update patient |
| DELETE | `/patients/{id}` | Delete patient (Admin only) |

### Visits

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/visits` | Search visits |
| GET | `/visits/{id}` | Get visit by ID |
| GET | `/visits/patient/{id}` | Get visits for patient |
| POST | `/visits` | Create new visit |
| PUT | `/visits/{id}` | Update visit |

### Compliance

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/compliance/audit-logs` | Get audit logs |
| GET | `/compliance/violations` | Get policy violations |
| GET | `/compliance/report` | Get compliance report |

### API Specification

The API is documented using **OpenAPI 3.1.0** specification with modern features:

- **Location**: [`specs/001-patient-registration/contracts/openapi.yaml`](specs/001-patient-registration/contracts/openapi.yaml)
- **Call Graph**: [`specs/001-patient-registration/contracts/api-call-graph.md`](specs/001-patient-registration/contracts/api-call-graph.md)

#### OpenAPI Access URLs

| Endpoint | URL | Description |
|----------|-----|-------------|
| **Doc Chooser** | `http://localhost:8096/api/docs.html` | Choose your preferred documentation UI |
| Swagger UI | `http://localhost:8096/api/swagger-ui.html` | Classic interactive API explorer |
| Scalar | `http://localhost:8096/api/scalar.html` | Modern, beautiful dark-mode UI |
| Redoc | `http://localhost:8096/api/redoc.html` | Clean 3-panel documentation |
| RapiDoc | `http://localhost:8096/api/rapidoc.html` | Customizable with themes |
| OpenAPI JSON | `http://localhost:8096/api/v3/api-docs` | Raw OpenAPI spec (JSON) |
| OpenAPI YAML | `http://localhost:8096/api/v3/api-docs.yaml` | Raw OpenAPI spec (YAML) |

#### OpenAPI 3.1.0 Features Used

| Feature | Description |
|---------|-------------|
| **Webhooks** | Real-time notifications for audit events and policy violations |
| **Nullable Types** | JSON Schema compatible `type: ["string", "null"]` |
| **Examples** | Request/response examples for each endpoint |
| **Security Headers** | `X-Access-Purpose`, `X-Emergency-Justification` headers |
| **Policy Headers** | Response headers: `X-Policy-Decision-Id`, `X-Fields-Masked` |

#### API Call Graph Overview

The diagram below shows the complete API call graph, illustrating how all endpoints connect to the policy enforcement layer. Authentication endpoints operate independently, while all patient, visit, and audit operations are routed through PEP-2 (API Authorization), PEP-3 (Field Filtering), and PEP-4 (Obligations), all of which query the central OPA engine for policy decisions.

```mermaid
flowchart TB
    subgraph "Authentication"
        LOGIN[POST /auth/login]
        LOGOUT[POST /auth/logout]
        REFRESH[POST /auth/refresh]
        ME[GET /auth/me]
    end

    subgraph "Patient Operations (DS-001)"
        direction TB
        P_LIST[GET /patients]
        P_CREATE[POST /patients]
        P_GET[GET /patients/:id]
        P_UPDATE[PUT /patients/:id]
        P_DELETE[DELETE /patients/:id]
    end

    subgraph "Visit Operations (DS-002)"
        V_LIST[GET /patients/:id/visits]
        V_CREATE[POST /patients/:id/visits]
        V_UPDATE[PUT /visits/:id]
    end

    subgraph "Reference Data"
        DEPTS[GET /departments]
        DOCS[GET /doctors]
    end

    subgraph "Audit (DS-006)"
        LOGS[GET /audit-logs]
        REPORTS[GET /compliance/reports]
    end

    subgraph "Policy Enforcement"
        PEP2[PEP-2: API AuthZ]
        PEP3[PEP-3: Field Filter]
        PEP4[PEP-4: Obligations]
        OPA[OPA Engine]
    end

    LOGIN --> ME
    P_LIST --> PEP2
    P_CREATE --> PEP2
    P_GET --> PEP2
    P_UPDATE --> PEP2
    P_DELETE --> PEP2
    V_LIST --> PEP2
    V_CREATE --> PEP2
    V_UPDATE --> PEP2
    LOGS --> PEP2
    REPORTS --> PEP2

    PEP2 --> OPA
    PEP2 --> PEP3
    PEP3 --> OPA
    PEP2 --> PEP4
    PEP4 --> OPA

    style PEP2 fill:#3498db,color:#fff
    style PEP3 fill:#27ae60,color:#fff
    style PEP4 fill:#9b59b6,color:#fff
    style OPA fill:#e74c3c,color:#fff
```

#### Endpoint Authorization Matrix

| Endpoint | Method | FRONT_DESK | NURSE | DOCTOR | ADMIN | Purpose Required |
|----------|--------|------------|-------|--------|-------|------------------|
| `/patients` | GET | READ | READ | READ | READ | Yes |
| `/patients` | POST | CREATE | - | - | CREATE | Yes |
| `/patients/{id}` | PUT | UPDATE | - | - | UPDATE | Yes |
| `/patients/{id}` | DELETE | - | - | - | DELETE | Yes |
| `/patients/{id}/visits` | GET | READ | READ | READ | READ | Yes |
| `/patients/{id}/visits` | POST | CREATE | - | - | CREATE | Yes |
| `/visits/{id}` | PUT | - | UPDATE | UPDATE | UPDATE | Yes |
| `/audit-logs` | GET | - | - | - | READ | Yes |

#### Response Headers

| Header | Description |
|--------|-------------|
| `X-Policy-Decision-Id` | UUID of the OPA policy decision (for audit) |
| `X-Fields-Masked` | Comma-separated list of masked fields |
| `X-RateLimit-Remaining` | Remaining requests in rate limit window |

#### Webhooks (OpenAPI 3.1.0 Feature)

The API supports real-time webhooks for security events:

| Webhook | Trigger | Payload |
|---------|---------|---------|
| `auditEvent` | Emergency access, high-sensitivity access | `AuditWebhookPayload` |
| `policyViolation` | User attempts unauthorized action | `PolicyViolationWebhookPayload` |

---

## Data Model

### Entity Relationship Diagram

The ER diagram below shows the complete data model for the system. Users register Patients who have Visits assigned to Doctors within Departments. Every data access generates an AuditLog entry, and every OPA policy decision is recorded in the PolicyDecisionLog for compliance traceability.

```mermaid
erDiagram
    User ||--o{ AuditLog : creates
    User ||--o{ Patient : registers
    User {
        UUID id PK
        string username UK
        string passwordHash
        string fullName
        Role role
        boolean active
        int failedLoginAttempts
        datetime lockedUntil
    }

    Patient ||--o{ Visit : has
    Patient {
        UUID id PK
        string patientId UK
        string fullName
        date dateOfBirth
        Gender gender
        string phone
        string email
        string address
        string emergencyContactName
        string emergencyContactPhone
    }

    Visit }o--|| Doctor : assignedTo
    Visit {
        string id PK
        string visitId UK
        datetime visitDate
        string visitType
        string chiefComplaint
        string diagnosis
        string notes
        boolean isEmergency
        string emergencyJustification
    }

    Doctor }o--|| Department : belongsTo
    Doctor {
        UUID id PK
        string name
        string specialization
        string licenseNumber
        boolean active
    }

    Department {
        UUID id PK
        string name
        string code UK
        string description
        boolean active
    }

    AuditLog {
        UUID id PK
        UUID userId FK
        string action
        string entityType
        UUID entityId
        jsonb oldValues
        jsonb newValues
        string purpose
        datetime timestamp
    }

    PolicyDecisionLog {
        UUID id PK
        UUID userId
        string policyQuery
        boolean decision
        string reason
        string datasetId
        string purpose
        int latencyMs
    }
```

### Roles

| Role | Description |
|------|-------------|
| `ADMIN` | Full system access |
| `DOCTOR` | Read patients, manage visits |
| `NURSE` | Read patients, update visits |
| `FRONT_DESK` | Register patients, create visits |

### Genders

| Value | Description |
|-------|-------------|
| `MALE` | Male |
| `FEMALE` | Female |
| `OTHER` | Other |

---

## Dataset Catalog

The system implements a **Data Catalog** that treats database tables as governed datasets. Each dataset has metadata controlling access, sensitivity, and allowed purposes.

### Catalog Overview

The diagram below visualizes the Data Catalog hierarchy. Datasets are organized into three tiers by classification: PHI datasets (red, highest sensitivity) contain patient demographics and visit records; Internal datasets (blue) manage users and audit logs; Reference datasets (green) hold department and doctor information with the lowest sensitivity level.

```mermaid
graph TB
    subgraph "Data Catalog"
        CAT[Data Catalog Manager]
    end

    subgraph "PHI Datasets (Protected Health Information)"
        DS1[DS-001<br/>Patient Demographics]
        DS2[DS-002<br/>Visit Records]
    end

    subgraph "Internal Datasets"
        DS3[DS-003<br/>User Management]
        DS6[DS-006<br/>Audit/Compliance]
    end

    subgraph "Reference Datasets"
        DS4[DS-004<br/>Departments]
        DS5[DS-005<br/>Doctors]
    end

    CAT --> DS1
    CAT --> DS2
    CAT --> DS3
    CAT --> DS4
    CAT --> DS5
    CAT --> DS6

    style DS1 fill:#e74c3c,color:#fff
    style DS2 fill:#e74c3c,color:#fff
    style DS3 fill:#3498db,color:#fff
    style DS6 fill:#3498db,color:#fff
    style DS4 fill:#27ae60,color:#fff
    style DS5 fill:#27ae60,color:#fff
```

### Dataset Definitions

| Dataset ID | Name | Database Table | Classification | Sensitivity | Retention |
|------------|------|----------------|----------------|-------------|-----------|
| **DS-001** | Patient Demographics | `patients` | PHI | HIGH | 7 years |
| **DS-002** | Visit Records | `visits` | PHI | HIGH | 7 years |
| **DS-003** | User Management | `users` | INTERNAL | MEDIUM | 3 years |
| **DS-004** | Departments | `departments` | REFERENCE | LOW | Indefinite |
| **DS-005** | Doctors | `doctors` | REFERENCE | LOW | Indefinite |
| **DS-006** | Audit/Compliance Logs | `audit_logs` | INTERNAL | HIGH | 10 years |

### Dataset Details

#### DS-001: Patient Demographics

**Classification**: PHI (Protected Health Information)
**Sensitivity**: HIGH
**Table**: `patients`

Contains personally identifiable patient information subject to HIPAA regulations.

| Field | Sensitivity | PII | Description |
|-------|-------------|-----|-------------|
| `id` | LOW | No | Internal UUID |
| `patient_id` | LOW | No | Human-readable ID (PAT-xxx) |
| `full_name` | **HIGH** | Yes | Patient's legal name |
| `date_of_birth` | **HIGH** | Yes | Birth date |
| `gender` | MEDIUM | No | Gender identity |
| `phone` | **HIGH** | Yes | Contact phone number |
| `email` | MEDIUM | Yes | Email address |
| `address` | **HIGH** | Yes | Physical address |
| `emergency_contact_name` | **HIGH** | Yes | Emergency contact |
| `emergency_contact_phone` | **HIGH** | Yes | Emergency phone |

**Allowed Purposes**: REGISTRATION, TREATMENT, BILLING, EMERGENCY

#### DS-002: Visit Records

**Classification**: PHI (Protected Health Information)
**Sensitivity**: HIGH
**Table**: `visits`

Contains patient visit history and clinical notes.

| Field | Sensitivity | Description |
|-------|-------------|-------------|
| `id` | LOW | Internal UUID |
| `visit_id` | LOW | Human-readable ID (VIS-xxx) |
| `patient_id` | LOW | Reference to patient |
| `visit_date` | LOW | Date of visit |
| `visit_type` | LOW | Type of visit |
| `chief_complaint` | MEDIUM | Reason for visit |
| `diagnosis` | **HIGH** | Medical diagnosis |
| `notes` | **HIGH** | Clinical notes |
| `doctor_id` | LOW | Assigned doctor |

**Allowed Purposes**: REGISTRATION, TREATMENT, EMERGENCY

#### DS-003: User Management

**Classification**: INTERNAL
**Sensitivity**: MEDIUM
**Table**: `users`

System user accounts and authentication data.

| Field | Sensitivity | Description |
|-------|-------------|-------------|
| `id` | LOW | Internal UUID |
| `username` | LOW | Login username |
| `password_hash` | **HIGH** | BCrypt password hash |
| `full_name` | MEDIUM | Staff member name |
| `role` | LOW | System role |
| `active` | LOW | Account status |
| `failed_login_attempts` | LOW | Security counter |

**Allowed Purposes**: AUDIT (Admin only)

#### DS-004: Departments

**Classification**: REFERENCE
**Sensitivity**: LOW
**Table**: `departments`

Hospital department reference data.

| Field | Sensitivity | Description |
|-------|-------------|-------------|
| `id` | LOW | Internal UUID |
| `name` | LOW | Department name |
| `code` | LOW | Short code |
| `description` | LOW | Description |
| `active` | LOW | Active status |

**Allowed Purposes**: REGISTRATION, TREATMENT, BILLING

#### DS-005: Doctors

**Classification**: REFERENCE
**Sensitivity**: LOW
**Table**: `doctors`

Medical staff reference data.

| Field | Sensitivity | Description |
|-------|-------------|-------------|
| `id` | LOW | Internal UUID |
| `name` | LOW | Doctor name |
| `specialization` | LOW | Medical specialty |
| `license_number` | LOW | Medical license |
| `department_id` | LOW | Primary department |
| `active` | LOW | Active status |

**Allowed Purposes**: REGISTRATION, TREATMENT

#### DS-006: Audit/Compliance Logs

**Classification**: INTERNAL
**Sensitivity**: HIGH
**Table**: `audit_logs`, `policy_decision_logs`

Compliance and audit trail data.

| Field | Sensitivity | Description |
|-------|-------------|-------------|
| `id` | LOW | Log entry UUID |
| `user_id` | LOW | Acting user |
| `action` | LOW | Action performed |
| `entity_type` | LOW | Affected entity type |
| `entity_id` | LOW | Affected entity ID |
| `old_values` | **HIGH** | Previous values (JSONB) |
| `new_values` | **HIGH** | New values (JSONB) |
| `purpose` | LOW | Access purpose |
| `ip_address` | LOW | Client IP |
| `timestamp` | LOW | Action timestamp |

**Allowed Purposes**: AUDIT (Admin only)

### Dataset Access by Role

The diagram below maps each role to the specific datasets it can access and the permitted operations (CRUD). Note that only ADMIN has access to DS-003 (Users) and DS-006 (Audit), enforcing strict separation between clinical operations and administrative oversight.

```mermaid
graph LR
    subgraph "Roles"
        ADMIN[ADMIN]
        DOC[DOCTOR]
        NUR[NURSE]
        FD[FRONT_DESK]
    end

    subgraph "PHI Datasets"
        DS1[DS-001 Patients]
        DS2[DS-002 Visits]
    end

    subgraph "Internal Datasets"
        DS3[DS-003 Users]
        DS6[DS-006 Audit]
    end

    subgraph "Reference Datasets"
        DS4[DS-004 Departments]
        DS5[DS-005 Doctors]
    end

    ADMIN -->|CRUD| DS1
    ADMIN -->|CRUD| DS2
    ADMIN -->|CRUD| DS3
    ADMIN -->|READ| DS6
    ADMIN -->|CRUD| DS4
    ADMIN -->|CRUD| DS5

    DOC -->|READ| DS1
    DOC -->|READ/UPDATE| DS2
    DOC -->|READ| DS4
    DOC -->|READ| DS5

    NUR -->|READ| DS1
    NUR -->|READ/UPDATE| DS2
    NUR -->|READ| DS4
    NUR -->|READ| DS5

    FD -->|CREATE/READ/UPDATE| DS1
    FD -->|CREATE/READ| DS2
    FD -->|READ| DS4
    FD -->|READ| DS5
```

| Role | DS-001 | DS-002 | DS-003 | DS-004 | DS-005 | DS-006 |
|------|--------|--------|--------|--------|--------|--------|
| **ADMIN** | CRUD | CRUD | CRUD | CRUD | CRUD | READ |
| **DOCTOR** | READ | READ, UPDATE | - | READ | READ | - |
| **NURSE** | READ | READ, UPDATE | - | READ | READ | - |
| **FRONT_DESK** | CRU | CR | - | READ | READ | - |

*Legend: C=Create, R=Read, U=Update, D=Delete*

### Dataset Access by Purpose

| Dataset | REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY |
|---------|--------------|-----------|---------|-------|-----------|
| **DS-001** Patients | Full Access | Full Access | Limited Fields | - | Full + Logged |
| **DS-002** Visits | Create/Read | Read/Update | - | - | Full + Logged |
| **DS-003** Users | - | - | - | Read Only | - |
| **DS-004** Departments | Read | Read | Read | - | - |
| **DS-005** Doctors | Read | Read | - | - | - |
| **DS-006** Audit | - | - | - | Read Only | - |

### Role to Dataset Mapping (Detailed)

This section shows exactly which datasets each role can access and what operations are permitted. The diagram below breaks out each role into its own subgraph with the specific CRUD permissions labeled on each dataset connection. Green nodes indicate datasets where the role can create records; red nodes indicate full CRUD access (ADMIN only).

```mermaid
flowchart TB
    subgraph "FRONT_DESK Role"
        FD[FRONT_DESK]
        FD --> FD_DS1[DS-001 Patients<br/>CREATE, READ, UPDATE]
        FD --> FD_DS2[DS-002 Visits<br/>CREATE, READ]
        FD --> FD_DS4[DS-004 Departments<br/>READ]
        FD --> FD_DS5[DS-005 Doctors<br/>READ]
    end

    subgraph "NURSE Role"
        NUR[NURSE]
        NUR --> N_DS1[DS-001 Patients<br/>READ]
        NUR --> N_DS2[DS-002 Visits<br/>READ, UPDATE]
        NUR --> N_DS4[DS-004 Departments<br/>READ]
        NUR --> N_DS5[DS-005 Doctors<br/>READ]
    end

    subgraph "DOCTOR Role"
        DOC[DOCTOR]
        DOC --> D_DS1[DS-001 Patients<br/>READ]
        DOC --> D_DS2[DS-002 Visits<br/>READ, UPDATE]
        DOC --> D_DS4[DS-004 Departments<br/>READ]
        DOC --> D_DS5[DS-005 Doctors<br/>READ]
    end

    subgraph "ADMIN Role"
        ADM[ADMIN]
        ADM --> A_DS1[DS-001 Patients<br/>CRUD]
        ADM --> A_DS2[DS-002 Visits<br/>CRUD]
        ADM --> A_DS3[DS-003 Users<br/>CRUD]
        ADM --> A_DS4[DS-004 Departments<br/>CRUD]
        ADM --> A_DS5[DS-005 Doctors<br/>CRUD]
        ADM --> A_DS6[DS-006 Audit<br/>READ]
    end

    style FD_DS1 fill:#27ae60,color:#fff
    style FD_DS2 fill:#27ae60,color:#fff
    style A_DS1 fill:#e74c3c,color:#fff
    style A_DS2 fill:#e74c3c,color:#fff
    style A_DS3 fill:#e74c3c,color:#fff
```

#### OPA Policy: Role-Dataset Mapping (catalog.rego)

```rego
# Role to Dataset Access Mapping
data.role_datasets = {
    "FRONT_DESK": ["DS-001", "DS-002", "DS-004", "DS-005"],
    "NURSE":      ["DS-001", "DS-002", "DS-004", "DS-005"],
    "DOCTOR":     ["DS-001", "DS-002", "DS-004", "DS-005"],
    "ADMIN":      ["DS-001", "DS-002", "DS-003", "DS-004", "DS-005", "DS-006"]
}

# Check if role can access dataset
role_has_dataset_access(role, dataset_id) {
    role == "ADMIN"  # Admin has access to all
}

role_has_dataset_access(role, dataset_id) {
    dataset_id in data.role_datasets[role]
}
```

### Dataset to Database Table Attribute Mapping

Each dataset maps to specific database tables and columns. This mapping defines what data is governed.

#### DS-001: Patient Demographics → `patients` Table

The ER diagram below shows the `patients` table schema with sensitivity annotations on each column. Fields marked as HIGH sensitivity and PII are subject to field-level masking by the `FieldFilteringAspect` when the user's declared purpose does not permit access to those fields.

```mermaid
erDiagram
    DS-001_PATIENTS {
        UUID id PK "LOW sensitivity"
        VARCHAR patient_id UK "LOW sensitivity"
        VARCHAR full_name "HIGH sensitivity - PII"
        DATE date_of_birth "HIGH sensitivity - PII"
        VARCHAR gender "MEDIUM sensitivity"
        VARCHAR phone "HIGH sensitivity - PII"
        VARCHAR email "MEDIUM sensitivity - PII"
        TEXT address "HIGH sensitivity - PII"
        VARCHAR emergency_contact_name "HIGH sensitivity - PII"
        VARCHAR emergency_contact_phone "HIGH sensitivity - PII"
        TIMESTAMP created_at "LOW sensitivity"
        TIMESTAMP updated_at "LOW sensitivity"
        UUID created_by FK "LOW sensitivity"
    }
```

| Dataset Field | DB Column | DB Type | Sensitivity | PII | Mask Pattern |
|---------------|-----------|---------|-------------|-----|--------------|
| `id` | `id` | UUID | LOW | No | - |
| `patient_id` | `patient_id` | VARCHAR(50) | LOW | No | - |
| `full_name` | `full_name` | VARCHAR(200) | **HIGH** | Yes | `***` |
| `date_of_birth` | `date_of_birth` | DATE | **HIGH** | Yes | `****-**-**` |
| `gender` | `gender` | VARCHAR(20) | MEDIUM | No | - |
| `phone` | `phone` | VARCHAR(20) | **HIGH** | Yes | `***-***-****` |
| `email` | `email` | VARCHAR(255) | MEDIUM | Yes | `***@***` |
| `address` | `address` | TEXT | **HIGH** | Yes | `***` |
| `emergency_contact_name` | `emergency_contact_name` | VARCHAR(200) | **HIGH** | Yes | `***` |
| `emergency_contact_phone` | `emergency_contact_phone` | VARCHAR(20) | **HIGH** | Yes | `***-***-****` |
| `created_at` | `created_at` | TIMESTAMP | LOW | No | - |
| `updated_at` | `updated_at` | TIMESTAMP | LOW | No | - |

#### DS-002: Visit Records → `visits` Table

The ER diagram below shows the `visits` table schema with sensitivity annotations. Clinical fields like `diagnosis` and `notes` are HIGH sensitivity and are only visible with TREATMENT or EMERGENCY purposes; other purposes see `[REDACTED]` in their place.

```mermaid
erDiagram
    DS-002_VISITS {
        UUID id PK "LOW sensitivity"
        VARCHAR visit_id UK "LOW sensitivity"
        UUID patient_id FK "LOW sensitivity"
        TIMESTAMP visit_date "LOW sensitivity"
        VARCHAR visit_type "LOW sensitivity"
        VARCHAR chief_complaint "MEDIUM sensitivity"
        TEXT diagnosis "HIGH sensitivity - Clinical"
        TEXT notes "HIGH sensitivity - Clinical"
        BOOLEAN is_emergency "LOW sensitivity"
        TEXT emergency_justification "MEDIUM sensitivity"
        UUID doctor_id FK "LOW sensitivity"
        UUID department_id FK "LOW sensitivity"
    }
```

| Dataset Field | DB Column | DB Type | Sensitivity | Clinical | Mask Pattern |
|---------------|-----------|---------|-------------|----------|--------------|
| `id` | `id` | UUID | LOW | No | - |
| `visit_id` | `visit_id` | VARCHAR(50) | LOW | No | - |
| `patient_id` | `patient_id` | UUID | LOW | No | - |
| `visit_date` | `visit_date` | TIMESTAMP | LOW | No | - |
| `visit_type` | `visit_type` | VARCHAR(50) | LOW | No | - |
| `chief_complaint` | `chief_complaint` | VARCHAR(500) | MEDIUM | Yes | - |
| `diagnosis` | `diagnosis` | TEXT | **HIGH** | Yes | `[REDACTED]` |
| `notes` | `notes` | TEXT | **HIGH** | Yes | `[REDACTED]` |
| `is_emergency` | `is_emergency` | BOOLEAN | LOW | No | - |
| `emergency_justification` | `emergency_justification` | TEXT | MEDIUM | No | - |
| `doctor_id` | `doctor_id` | UUID | LOW | No | - |
| `department_id` | `department_id` | UUID | LOW | No | - |

#### DS-003: User Management → `users` Table

| Dataset Field | DB Column | DB Type | Sensitivity | Description |
|---------------|-----------|---------|-------------|-------------|
| `id` | `id` | UUID | LOW | User identifier |
| `username` | `username` | VARCHAR(50) | LOW | Login name |
| `password_hash` | `password_hash` | VARCHAR(255) | **HIGH** | BCrypt hash (never exposed) |
| `full_name` | `full_name` | VARCHAR(200) | MEDIUM | Staff name |
| `role` | `role` | VARCHAR(50) | LOW | System role |
| `active` | `active` | BOOLEAN | LOW | Account status |
| `failed_login_attempts` | `failed_login_attempts` | INTEGER | LOW | Security counter |
| `locked_until` | `locked_until` | TIMESTAMP | LOW | Lockout expiry |

#### DS-004: Departments → `departments` Table

| Dataset Field | DB Column | DB Type | Sensitivity | Description |
|---------------|-----------|---------|-------------|-------------|
| `id` | `id` | UUID | LOW | Department ID |
| `name` | `name` | VARCHAR(100) | LOW | Department name |
| `code` | `code` | VARCHAR(20) | LOW | Short code |
| `description` | `description` | TEXT | LOW | Description |
| `active` | `active` | BOOLEAN | LOW | Active status |

#### DS-005: Doctors → `doctors` Table

| Dataset Field | DB Column | DB Type | Sensitivity | Description |
|---------------|-----------|---------|-------------|-------------|
| `id` | `id` | UUID | LOW | Doctor ID |
| `name` | `name` | VARCHAR(200) | LOW | Doctor name |
| `specialization` | `specialization` | VARCHAR(100) | LOW | Medical specialty |
| `license_number` | `license_number` | VARCHAR(50) | LOW | Medical license |
| `department_id` | `department_id` | UUID | LOW | Primary department |
| `active` | `active` | BOOLEAN | LOW | Active status |

#### DS-006: Audit Logs → `audit_logs` + `policy_decision_logs` Tables

| Dataset Field | DB Column | DB Type | Sensitivity | Description |
|---------------|-----------|---------|-------------|-------------|
| `id` | `id` | UUID | LOW | Log entry ID |
| `user_id` | `user_id` | UUID | LOW | Acting user |
| `action` | `action` | VARCHAR(50) | LOW | Action type |
| `entity_type` | `entity_type` | VARCHAR(50) | LOW | Affected entity |
| `entity_id` | `entity_id` | UUID | LOW | Entity ID |
| `old_values` | `old_values` | JSONB | **HIGH** | Previous state |
| `new_values` | `new_values` | JSONB | **HIGH** | New state |
| `purpose` | `purpose` | VARCHAR(50) | LOW | Access purpose |
| `ip_address` | `ip_address` | VARCHAR(45) | LOW | Client IP |
| `timestamp` | `timestamp` | TIMESTAMP | LOW | Event time |

### Complete Mapping Summary

The diagram below provides a complete end-to-end view of how roles map to datasets, which in turn map to database tables. This three-layer mapping (Role → Dataset → Table) is the foundation of the catalog-driven governance model, ensuring every data access is traceable from the user's role through the dataset abstraction to the physical database table.

```mermaid
graph LR
    subgraph "Roles"
        R1[FRONT_DESK]
        R2[NURSE]
        R3[DOCTOR]
        R4[ADMIN]
    end

    subgraph "Datasets"
        D1[DS-001]
        D2[DS-002]
        D3[DS-003]
        D4[DS-004]
        D5[DS-005]
        D6[DS-006]
    end

    subgraph "Database Tables"
        T1[patients]
        T2[visits]
        T3[users]
        T4[departments]
        T5[doctors]
        T6[audit_logs]
    end

    R1 --> D1
    R1 --> D2
    R1 --> D4
    R1 --> D5

    R2 --> D1
    R2 --> D2
    R2 --> D4
    R2 --> D5

    R3 --> D1
    R3 --> D2
    R3 --> D4
    R3 --> D5

    R4 --> D1
    R4 --> D2
    R4 --> D3
    R4 --> D4
    R4 --> D5
    R4 --> D6

    D1 --> T1
    D2 --> T2
    D3 --> T3
    D4 --> T4
    D5 --> T5
    D6 --> T6
```

| Role | Allowed Datasets | Database Tables Accessible |
|------|------------------|---------------------------|
| **FRONT_DESK** | DS-001, DS-002, DS-004, DS-005 | patients, visits, departments, doctors |
| **NURSE** | DS-001, DS-002, DS-004, DS-005 | patients, visits, departments, doctors |
| **DOCTOR** | DS-001, DS-002, DS-004, DS-005 | patients, visits, departments, doctors |
| **ADMIN** | DS-001 to DS-006 (ALL) | patients, visits, users, departments, doctors, audit_logs |

### Functionality → Role → Dataset → DB Attribute Mapping

This section provides complete traceability from business functionality down to the actual database attributes accessed, **including the OPA policies that enforce each authorization decision**.

#### Complete Mapping Diagram with OPA Policies

The diagram below shows the complete traceability chain from business functionalities through OPA policies to roles, datasets, and database tables. Each request flows left-to-right: the business function triggers `api.allow_request`, which invokes `rbac.has_permission` to verify the user's role, then `catalog.allow_dataset_access` to validate dataset permissions, and finally `field.visible_fields` to determine which columns are returned unmasked.

```mermaid
flowchart LR
    subgraph "Business Functionalities"
        F1[Register Patient]
        F2[Search Patients]
        F3[Update Patient]
        F4[Create Visit]
        F5[Update Visit Notes]
        F6[View Audit Logs]
        F7[Manage Users]
    end

    subgraph "OPA Policies"
        P1[api.allow_request]
        P2[catalog.allow_dataset_access]
        P3[field.visible_fields]
        P4[rbac.has_permission]
    end

    subgraph "Roles"
        R1[FRONT_DESK]
        R2[NURSE]
        R3[DOCTOR]
        R4[ADMIN]
    end

    subgraph "Datasets"
        D1[DS-001 Patients]
        D2[DS-002 Visits]
        D3[DS-003 Users]
        D4[DS-004 Departments]
        D5[DS-005 Doctors]
        D6[DS-006 Audit]
    end

    subgraph "DB Tables"
        T1[patients]
        T2[visits]
        T3[users]
        T4[departments]
        T5[doctors]
        T6[audit_logs]
    end

    F1 --> P1
    F2 --> P1
    F3 --> P1
    F4 --> P1
    F5 --> P1
    F6 --> P1
    F7 --> P1

    P1 --> P4
    P4 --> R1
    P4 --> R2
    P4 --> R3
    P4 --> R4

    R1 --> P2
    R2 --> P2
    R3 --> P2
    R4 --> P2

    P2 --> D1
    P2 --> D2
    P2 --> D3
    P2 --> D4
    P2 --> D5
    P2 --> D6

    D1 --> P3
    D2 --> P3
    P3 --> T1
    P3 --> T2
    D3 --> T3
    D4 --> T4
    D5 --> T5
    D6 --> T6

    style P1 fill:#e74c3c,color:#fff
    style P2 fill:#3498db,color:#fff
    style P3 fill:#27ae60,color:#fff
    style P4 fill:#9b59b6,color:#fff
```

#### OPA Policy Chain

Each request passes through multiple OPA policies in sequence. The flowchart below shows this chain: the request enters PEP-2 which queries `api.allow_request` (red), then validates RBAC permissions and dataset access (blue), proceeds to execute business logic and the database query, and finally passes through PEP-3 which queries `field.visible_fields` (green) to mask sensitive fields before the response is returned.

```mermaid
flowchart TB
    REQ[API Request] --> PEP2[PEP-2: PolicyEnforcementFilter]
    PEP2 --> OPA1{OPA: api.allow_request}
    OPA1 -->|Check| RBAC[rbac.has_permission]
    RBAC -->|Role + Resource + Action| OPA2{OPA: catalog.allow_dataset_access}
    OPA2 -->|Dataset + Purpose| BIZ[Business Logic]
    BIZ --> DB[(Database)]
    DB --> PEP3[PEP-3: FieldFilteringAspect]
    PEP3 --> OPA3{OPA: field.visible_fields}
    OPA3 -->|Purpose + Sensitivity| RESP[Filtered Response]

    style OPA1 fill:#e74c3c,color:#fff
    style OPA2 fill:#3498db,color:#fff
    style OPA3 fill:#27ae60,color:#fff
```

#### OPA Policy Reference by Functionality

| Functionality | OPA Package | Rule | Policy File |
|---------------|-------------|------|-------------|
| API Authorization | `api` | `allow_request` | `authz.rego` |
| Role Permissions | `rbac` | `has_permission`, `can_access` | `rbac.rego` |
| Dataset Access | `catalog` | `allow_dataset_access` | `catalog.rego` |
| Field Visibility | `field` | `visible_fields`, `filter_response` | `field_governance.rego` |
| Purpose Validation | `catalog` | `purpose_allows_action` | `catalog.rego` |
| Obligations | `obligations` | `required_obligations` | `obligations.rego` |

#### OPA Policy Evaluation Sequence Diagram

The following sequence diagram shows the complete flow of a patient search request through all OPA policy evaluation points:

```mermaid
sequenceDiagram
    autonumber
    participant U as User/Frontend
    participant API as Spring Boot API
    participant JWT as JwtAuthenticationFilter
    participant PEF as PolicyEnforcementFilter
    participant OPA as OPA Engine
    participant SVC as PatientService
    participant DB as PostgreSQL
    participant FFA as FieldFilteringAspect

    U->>API: GET /api/patients?search=john<br/>Authorization: Bearer <token><br/>X-Access-Purpose: TREATMENT

    rect rgb(255, 240, 240)
        Note over JWT: PEP-1: Authentication
        API->>JWT: Filter request
        JWT->>JWT: Validate JWT token
        JWT->>JWT: Extract UserPrincipal<br/>(id, role, username)
        JWT-->>API: Authentication set in SecurityContext
    end

    rect rgb(240, 248, 255)
        Note over PEF,OPA: PEP-2: API Authorization
        API->>PEF: Filter request
        PEF->>PEF: Extract resource=patients<br/>action=READ, purpose=TREATMENT
        PEF->>OPA: POST /v1/data/api/allow_request
        Note right of OPA: Input JSON:<br/>{user: {id, role, authenticated},<br/>resource: "patients",<br/>action: "READ",<br/>purpose: "TREATMENT",<br/>dataset_id: "DS-001"}
        OPA->>OPA: Evaluate rbac.has_permission<br/>NURSE can READ patients ✓
        OPA->>OPA: Evaluate catalog.allow_dataset_access<br/>DS-001 allows TREATMENT ✓
        OPA-->>PEF: {allow: true, decision_id: "dec-123"}
        PEF-->>API: Request allowed
    end

    rect rgb(240, 255, 240)
        Note over SVC,DB: Business Logic
        API->>SVC: searchPatients("john")
        SVC->>DB: SELECT * FROM patients<br/>WHERE full_name ILIKE '%john%'
        DB-->>SVC: Patient records
    end

    rect rgb(255, 248, 240)
        Note over FFA,OPA: PEP-3: Field Filtering
        SVC-->>FFA: Return patient list
        FFA->>OPA: POST /v1/data/field/filter_response
        Note right of OPA: Input JSON:<br/>{user: {role: "NURSE"},<br/>dataset_id: "DS-001",<br/>purpose: "TREATMENT"}
        OPA->>OPA: Evaluate field.visible_fields<br/>Check sensitivity + purpose
        OPA-->>FFA: {visible_fields: [id, name, dob, phone],<br/>masked_fields: [email, address],<br/>mask_patterns: {email: "***@***"}}
        FFA->>FFA: Apply field masks<br/>email → "***@***"<br/>address → "***"
        FFA-->>API: Filtered response
    end

    rect rgb(248, 240, 255)
        Note over API: PEP-4: Audit Logging
        API->>API: Log audit event<br/>{user, action, resource,<br/>purpose, fields_accessed}
    end

    API-->>U: 200 OK<br/>{patients: [...],<br/>X-Policy-Decision-Id: dec-123,<br/>X-Fields-Masked: email,address}
```

#### Emergency Access Sequence Diagram

When emergency access is requested, additional obligation checks are performed:

```mermaid
sequenceDiagram
    autonumber
    participant U as User/Frontend
    participant API as Spring Boot API
    participant PEF as PolicyEnforcementFilter
    participant OPA as OPA Engine
    participant OBL as ObligationsAspect
    participant SVC as PatientService

    U->>API: GET /api/patients/123<br/>X-Access-Purpose: EMERGENCY<br/>X-Emergency-Justification: "Patient cardiac arrest in ER"

    rect rgb(255, 235, 235)
        Note over PEF,OPA: PEP-2: Authorization + Obligation Check
        API->>PEF: Filter request
        PEF->>OPA: POST /v1/data/api/allow_request
        Note right of OPA: purpose: "EMERGENCY"
        OPA->>OPA: Check rbac.has_permission ✓
        OPA->>OPA: Check catalog.allow_dataset_access<br/>EMERGENCY allows all actions ✓
        OPA->>OPA: Check obligations.required_obligations<br/>OBL-001: justification_required
        OPA-->>PEF: {allow: true,<br/>obligations: [{id: "OBL-001",<br/>type: "justification_required",<br/>min_length: 10}]}
    end

    rect rgb(255, 248, 220)
        Note over OBL: Obligation Enforcement
        PEF->>OBL: Check obligations
        OBL->>OBL: Validate justification header<br/>"Patient cardiac arrest in ER"<br/>Length: 28 chars ≥ 10 ✓
        OBL-->>PEF: Obligations satisfied
    end

    PEF-->>API: Request allowed

    rect rgb(240, 255, 240)
        API->>SVC: getPatient(123)
        Note over SVC: No field filtering for EMERGENCY
        SVC-->>API: Full patient record<br/>(ALL fields visible)
    end

    rect rgb(248, 240, 255)
        Note over API: Enhanced Audit Logging
        API->>API: Log EMERGENCY access<br/>{purpose: "EMERGENCY",<br/>justification: "Patient cardiac...",<br/>all_fields_accessed: true}
    end

    API-->>U: 200 OK<br/>{patient: {all fields},<br/>X-Emergency-Access: true}
```

#### Access Denied Sequence Diagram

When a user attempts an unauthorized action:

```mermaid
sequenceDiagram
    autonumber
    participant U as User/Frontend
    participant API as Spring Boot API
    participant PEF as PolicyEnforcementFilter
    participant OPA as OPA Engine

    U->>API: DELETE /api/patients/123<br/>Authorization: Bearer <nurse-token><br/>X-Access-Purpose: REGISTRATION

    rect rgb(255, 230, 230)
        Note over PEF,OPA: PEP-2: Authorization Check
        API->>PEF: Filter request
        PEF->>PEF: Extract resource=patients<br/>action=DELETE
        PEF->>OPA: POST /v1/data/api/allow_request
        Note right of OPA: {user.role: "NURSE",<br/>resource: "patients",<br/>action: "DELETE"}
        OPA->>OPA: Evaluate rbac.has_permission<br/>NURSE permissions: [READ]<br/>DELETE not in permissions ✗
        OPA-->>PEF: {allow: false,<br/>reason: "Role NURSE cannot DELETE patients"}
    end

    rect rgb(255, 200, 200)
        Note over PEF: Policy Violation
        PEF->>PEF: Throw PolicyViolationException
        PEF-->>API: 403 Forbidden
    end

    rect rgb(248, 240, 255)
        Note over API: Audit Failed Attempt
        API->>API: Log denied access<br/>{user, action: "DELETE",<br/>resource: "patients",<br/>decision: "DENIED",<br/>reason: "Insufficient permissions"}
    end

    API-->>U: 403 Forbidden<br/>{error: {code: "AUTHORIZATION_ERROR",<br/>message: "Role NURSE cannot DELETE patients"}}
```

#### Functionality: Register Patient

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Register New Patient | Create patient record with demographics |
| **Allowed Roles** | FRONT_DESK, ADMIN | Staff who handle patient intake |
| **Purpose** | REGISTRATION | Required access purpose |
| **Datasets** | DS-001 (patients), DS-004 (departments), DS-005 (doctors) | Reference data for dropdowns |
| **Action** | CREATE | Insert new record |
| **DB Table** | `patients` | Primary table |
| **Attributes Written** | `full_name`, `date_of_birth`, `gender`, `phone`, `email`, `address`, `emergency_contact_name`, `emergency_contact_phone` | Patient demographics |
| **Auto-Generated** | `id`, `patient_id`, `created_at`, `created_by` | System-managed fields |

**OPA Policy Evaluation:**

| Policy Package | Rule | Input | Expected Result |
|----------------|------|-------|-----------------|
| `api` | `allow_request` | `{user.role: "FRONT_DESK", resource: "patients", action: "CREATE"}` | `true` |
| `catalog` | `allow_dataset_access` | `{dataset_id: "DS-001", purpose: "REGISTRATION", action: "CREATE"}` | `true` |
| `rbac` | `has_permission` | `{role: "FRONT_DESK", resource: "patients", action: "create"}` | `true` |

**OPA Query Example:**
```rego
# Query: data.api.allow_request
# Input:
{
  "user": {"id": "user-123", "role": "FRONT_DESK", "authenticated": true},
  "resource": "patients",
  "action": "CREATE",
  "purpose": "REGISTRATION",
  "dataset_id": "DS-001"
}
# Result: true
```

The flowchart below traces the authorization path for patient registration: the function requires an OPA policy check, is restricted to FRONT_DESK and ADMIN roles, must use the REGISTRATION purpose, accesses the DS-001 dataset, writes to the `patients` table, and stores the listed demographic attributes.

```mermaid
flowchart LR
    F[Register Patient] --> OPA{OPA Policy Check}
    OPA --> R[FRONT_DESK<br/>ADMIN]
    R --> P[Purpose:<br/>REGISTRATION]
    P --> D[DS-001<br/>Patients]
    D --> T[patients table]
    T --> A[full_name<br/>date_of_birth<br/>phone<br/>email<br/>address]

    style OPA fill:#e74c3c,color:#fff
```

#### Functionality: Search Patients

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Search Existing Patients | Find patients by ID, name, or phone |
| **Allowed Roles** | FRONT_DESK, NURSE, DOCTOR, ADMIN | All clinical staff |
| **Purpose** | REGISTRATION, TREATMENT, BILLING | Depends on user's task |
| **Datasets** | DS-001 (patients) | Patient data |
| **Action** | READ | Query records |
| **DB Table** | `patients` | Search table |
| **Attributes Returned** | Varies by purpose (see below) | Field-level filtering applies |

**OPA Policy Evaluation:**

| Policy Package | Rule | Input | Expected Result |
|----------------|------|-------|-----------------|
| `api` | `allow_request` | `{user.role: "NURSE", resource: "patients", action: "READ"}` | `true` |
| `catalog` | `allow_dataset_access` | `{dataset_id: "DS-001", purpose: "TREATMENT", action: "READ"}` | `true` |
| `field` | `visible_fields` | `{dataset_id: "DS-001", purpose: "TREATMENT"}` | `[id, patient_id, full_name, dob, phone]` |
| `field` | `filter_response` | `{dataset_id: "DS-001", purpose: "BILLING"}` | `{masked_fields: [full_name, dob, phone]}` |

**OPA Query Example (Field Filtering):**
```rego
# Query: data.field.filter_response
# Input:
{
  "user": {"id": "user-456", "role": "NURSE", "authenticated": true},
  "dataset_id": "DS-001",
  "purpose": "TREATMENT"
}
# Result:
{
  "visible_fields": ["id", "patient_id", "full_name", "date_of_birth", "phone", "emergency_name"],
  "masked_fields": ["email", "address"],
  "mask_patterns": {"email": "***@***", "address": "***"}
}
```

**Field Visibility by Purpose**:

| Attribute | REGISTRATION | TREATMENT | BILLING | OPA Rule |
|-----------|--------------|-----------|---------|----------|
| `id` | Visible | Visible | Visible | `allowed_purposes: ["*"]` |
| `patient_id` | Visible | Visible | Visible | `allowed_purposes: ["*"]` |
| `full_name` | Visible | Visible | **Masked** | `allowed_purposes: ["REGISTRATION", "TREATMENT"]` |
| `date_of_birth` | Visible | Visible | **Masked** | `allowed_purposes: ["REGISTRATION", "TREATMENT"]` |
| `phone` | Visible | Visible | **Masked** | `allowed_purposes: ["REGISTRATION", "TREATMENT"]` |
| `email` | Visible | **Masked** | Visible | `allowed_purposes: ["REGISTRATION", "BILLING"]` |
| `address` | Visible | **Masked** | Visible | `allowed_purposes: ["REGISTRATION", "BILLING"]` |

#### Functionality: Update Patient Details

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Update Patient Information | Modify existing patient record |
| **Allowed Roles** | FRONT_DESK, ADMIN | Registration staff only |
| **Purpose** | REGISTRATION | Required purpose |
| **Datasets** | DS-001 (patients) | Patient data |
| **Action** | UPDATE | Modify record |
| **DB Table** | `patients` | Target table |
| **Attributes Writable** | `full_name`, `phone`, `email`, `address`, `emergency_contact_name`, `emergency_contact_phone` | Modifiable fields |
| **Attributes Read-Only** | `id`, `patient_id`, `date_of_birth`, `created_at` | Cannot be changed |
| **Auto-Updated** | `updated_at` | System-managed |

#### Functionality: Create Visit

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Record Patient Visit | Create new visit record |
| **Allowed Roles** | FRONT_DESK, ADMIN | Intake staff |
| **Purpose** | REGISTRATION | Required purpose |
| **Datasets** | DS-002 (visits), DS-001 (patients), DS-004 (departments), DS-005 (doctors) | Visit and reference data |
| **Action** | CREATE | Insert new record |
| **DB Table** | `visits` | Primary table |
| **Attributes Written** | `patient_id`, `visit_date`, `visit_type`, `department_id`, `doctor_id`, `chief_complaint` | Visit details |
| **Auto-Generated** | `id`, `visit_id`, `created_at`, `created_by` | System-managed |

The flowchart below traces the authorization path for visit creation. FRONT_DESK staff with REGISTRATION purpose can create visits, which requires access to three datasets simultaneously: DS-002 (visits data), DS-004 (departments for dropdown selection), and DS-005 (doctors for assignment).

```mermaid
flowchart LR
    F[Create Visit] --> R[FRONT_DESK]
    R --> P[Purpose:<br/>REGISTRATION]
    P --> D1[DS-002 Visits]
    P --> D2[DS-004 Departments]
    P --> D3[DS-005 Doctors]
    D1 --> T[visits table]
    T --> A[visit_date<br/>visit_type<br/>department_id<br/>doctor_id]
```

#### Functionality: Update Visit Notes

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Add/Update Clinical Notes | Document diagnosis and notes |
| **Allowed Roles** | NURSE, DOCTOR, ADMIN | Clinical staff |
| **Purpose** | TREATMENT | Required purpose |
| **Datasets** | DS-002 (visits) | Visit data |
| **Action** | UPDATE | Modify record |
| **DB Table** | `visits` | Target table |
| **Attributes Writable** | `diagnosis`, `notes`, `chief_complaint` | Clinical documentation |
| **Attributes Read-Only** | `id`, `visit_id`, `patient_id`, `visit_date`, `created_at` | Cannot be changed |

The flowchart below shows the authorization path for updating visit notes. Only clinical staff (NURSE, DOCTOR) can perform this action, and they must declare TREATMENT as their access purpose. This ensures only users actively providing patient care can modify clinical documentation.

```mermaid
flowchart LR
    F[Update Visit Notes] --> R[NURSE<br/>DOCTOR]
    R --> P[Purpose:<br/>TREATMENT]
    P --> D[DS-002 Visits]
    D --> T[visits table]
    T --> A[diagnosis<br/>notes<br/>chief_complaint]
```

#### Functionality: View Audit Logs

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Review Compliance Logs | View system audit trail |
| **Allowed Roles** | ADMIN | Administrators only |
| **Purpose** | AUDIT | Required purpose |
| **Datasets** | DS-006 (audit) | Audit data |
| **Action** | READ | Query only |
| **DB Tables** | `audit_logs`, `policy_decision_logs` | Audit tables |
| **Attributes Readable** | All fields | Full access for compliance |
| **Attributes Writable** | None | Append-only logs |

#### Functionality: Manage Users

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | User Administration | Create/update/deactivate users |
| **Allowed Roles** | ADMIN | Administrators only |
| **Purpose** | AUDIT | Required purpose |
| **Datasets** | DS-003 (users) | User data |
| **Action** | CREATE, READ, UPDATE, DELETE | Full CRUD |
| **DB Table** | `users` | User table |
| **Attributes Writable** | `username`, `full_name`, `role`, `active` | User management |
| **Attributes Protected** | `password_hash` | Set via separate process |
| **Never Exposed** | `password_hash`, `failed_login_attempts`, `locked_until` | Security fields |

#### Complete Traceability Matrix

| Functionality | Roles | Purpose | Dataset | DB Table | Key Attributes |
|---------------|-------|---------|---------|----------|----------------|
| Register Patient | FRONT_DESK, ADMIN | REGISTRATION | DS-001 | patients | full_name, dob, phone, email, address |
| Search Patients | ALL | REGISTRATION, TREATMENT, BILLING | DS-001 | patients | Filtered by purpose |
| Update Patient | FRONT_DESK, ADMIN | REGISTRATION | DS-001 | patients | phone, email, address |
| Delete Patient | ADMIN | REGISTRATION | DS-001 | patients | (soft delete) |
| Create Visit | FRONT_DESK, ADMIN | REGISTRATION | DS-002 | visits | visit_date, department_id, doctor_id |
| Update Visit | NURSE, DOCTOR, ADMIN | TREATMENT | DS-002 | visits | diagnosis, notes |
| View Visits | ALL | REGISTRATION, TREATMENT | DS-002 | visits | Filtered by purpose |
| View Departments | ALL | REGISTRATION, TREATMENT, BILLING | DS-004 | departments | name, code |
| View Doctors | ALL | REGISTRATION, TREATMENT | DS-005 | doctors | name, specialization |
| View Audit Logs | ADMIN | AUDIT | DS-006 | audit_logs | All fields |
| Manage Users | ADMIN | AUDIT | DS-003 | users | username, role, active |

#### Emergency Access Override

| Layer | Component | Details |
|-------|-----------|---------|
| **Functionality** | Emergency Data Access | Override normal restrictions |
| **Allowed Roles** | ALL authenticated users | Anyone in emergency |
| **Purpose** | EMERGENCY | Must be declared |
| **Obligation** | OBL-001 | Justification required (10+ chars) |
| **Datasets** | DS-001, DS-002 | Patient and visit data |
| **Action** | CREATE, READ, UPDATE, DELETE | Full access |
| **Special Logging** | Enhanced audit trail | All access logged with justification |
| **Attributes Visible** | ALL | No field masking |

The flowchart below illustrates the emergency access override path. Any authenticated user can request EMERGENCY access, but obligation OBL-001 requires a justification of at least 10 characters. If the justification is missing or too short, the request is denied with HTTP 428. If satisfied, the user gets full access to all fields in DS-001 and DS-002 with no masking, but every detail is written to an enhanced audit log for compliance review.

```mermaid
flowchart LR
    F[Emergency Access] --> R[Any Role]
    R --> P[Purpose:<br/>EMERGENCY]
    P --> O{Obligation<br/>OBL-001}
    O -->|No Justification| DENY[428 Denied]
    O -->|Justification OK| D[DS-001, DS-002]
    D --> T[patients, visits]
    T --> A[ALL FIELDS<br/>No Masking]
    A --> L[Enhanced<br/>Audit Log]
```

### Catalog Sync with OPA

The data catalog is synchronized to OPA as a JSON bundle for policy decisions:

```json
{
  "catalog": {
    "datasets": {
      "DS-001": {
        "name": "patients",
        "classification": "PHI",
        "sensitivity": "HIGH",
        "allowed_purposes": ["REGISTRATION", "TREATMENT", "BILLING", "EMERGENCY"],
        "fields": {
          "full_name": {"sensitivity": "HIGH", "pii": true},
          "date_of_birth": {"sensitivity": "HIGH", "pii": true},
          "phone": {"sensitivity": "HIGH", "pii": true},
          "email": {"sensitivity": "MEDIUM", "pii": true}
        }
      },
      "DS-002": {
        "name": "visits",
        "classification": "PHI",
        "sensitivity": "HIGH",
        "allowed_purposes": ["REGISTRATION", "TREATMENT", "EMERGENCY"]
      }
    }
  }
}
```

> **Implementation Note:** In the current implementation, the catalog metadata above is not loaded as a separate JSON bundle file. Instead, it is embedded directly in the Rego policy `data.*` blocks within `catalog.rego` (role-dataset mappings, purpose-action mappings, dataset-purpose mappings) and `field_governance.rego` (field definitions, sensitivity classifications, mask patterns). This approach simplifies deployment since policies and catalog data are co-located in the same Rego files mounted into the OPA container.

---

## Policy Enforcement

### Authorization Flow

The sequence diagram below shows the complete authorization flow for a typical API request. The request passes through the JWT filter for token validation, then the Policy Enforcement Filter queries OPA with the user's context (role, resource, action, and purpose). If OPA allows the request, it proceeds to the business service and database; if denied, a 403 Forbidden response is returned immediately.

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant JWT as JWT Filter
    participant PEF as Policy Filter
    participant OPA as OPA
    participant SVC as Service
    participant DB as Database

    FE->>JWT: Request + Bearer Token
    JWT->>JWT: Validate JWT
    JWT->>PEF: Set SecurityContext
    PEF->>OPA: Evaluate Policy
    Note over PEF,OPA: {user, resource, action, purpose}
    OPA-->>PEF: Decision (allow/deny)
    alt Allowed
        PEF->>SVC: Process request
        SVC->>DB: Data operation
        DB-->>SVC: Result
        SVC->>SVC: Create AuditLog
        SVC-->>FE: Response
    else Denied
        PEF-->>FE: 403 Forbidden
    end
```

### Policy Decision Flow

The flowchart below details the decision tree for every incoming request. Starting with JWT validation, the flow checks whether the endpoint requires policy evaluation (authentication and documentation endpoints are skipped), queries OPA for a policy decision, logs the result, and either proceeds to business logic or returns 403 Forbidden.

```mermaid
flowchart TD
    A[Request Received] --> B{JWT Valid?}
    B -->|No| C[401 Unauthorized]
    B -->|Yes| D[Extract User Context]
    D --> E[Extract Resource/Action]
    E --> F{Skip Policy?}
    F -->|Yes: /auth, /docs| G[Process Request]
    F -->|No| H[Query OPA]
    H --> I{Policy Decision}
    I -->|Allow| J[Log Decision]
    J --> G
    I -->|Deny| K[403 Forbidden]
    G --> L[Execute Business Logic]
    L --> M[Create Audit Log]
    M --> N[Return Response]
```

### OPA Policy Structure

The OPA policies are organized into six Rego files, each handling a distinct aspect of the authorization model. Together they form a comprehensive policy engine that can be updated at runtime without redeploying the application.

```text
opa/policies/
├── authz.rego          # API authorization rules
├── catalog.rego        # Data catalog access
├── rbac.rego           # Role-based access control
├── field_governance.rego # Field-level filtering
├── obligations.rego    # Policy obligations
└── purpose_access.rego # Purpose validation
```

---

## OPA Policy Details

### 1. API Authorization (authz.rego)

Controls which resources each role can access at the API gateway level. The flowchart below shows the decision logic: unauthenticated requests are immediately rejected with 401, ADMIN gets full access, and all other roles are checked against the permissions matrix to determine if their role permits the requested action on the target resource.

```mermaid
graph TB
    subgraph "authz.rego - API Gateway Authorization"
        REQ[Incoming Request] --> AUTH{Authenticated?}
        AUTH -->|No| DENY[401 Unauthorized]
        AUTH -->|Yes| ROLE{Check Role}
        ROLE --> ADMIN[ADMIN]
        ROLE --> DOC[DOCTOR]
        ROLE --> NUR[NURSE]
        ROLE --> FD[FRONT_DESK]
        ADMIN -->|Full Access| ALLOW[Allow Request]
        DOC --> PERM{Has Permission?}
        NUR --> PERM
        FD --> PERM
        PERM -->|Yes| ALLOW
        PERM -->|No| FORBID[403 Forbidden]
    end
```

#### Resource Permissions Matrix

| Role | patients | visits | departments | doctors | compliance | users |
|------|----------|--------|-------------|---------|------------|-------|
| **ADMIN** | CRUD | CRUD | CRUD | CRUD | READ | CRUD |
| **DOCTOR** | READ | READ, UPDATE | READ | READ | READ | - |
| **NURSE** | READ | READ, UPDATE | READ | READ | READ | - |
| **FRONT_DESK** | CREATE, READ, UPDATE | CREATE, READ | READ | READ | READ | - |

### 2. Data Catalog Access (catalog.rego)

Controls which datasets users can access based on role and purpose. This policy layer adds a data-centric access control on top of the API-level RBAC, ensuring that even if a role has API access, it can only reach datasets classified for its function.

#### Dataset Catalog

| Dataset ID | Description | Data Classification |
|------------|-------------|---------------------|
| **DS-001** | Patient Demographics | PHI - Protected Health Information |
| **DS-002** | Visit Records | PHI - Protected Health Information |
| **DS-003** | User Management | Internal - System Data |
| **DS-004** | Departments | Internal - Reference Data |
| **DS-005** | Doctors | Internal - Staff Data |
| **DS-006** | Compliance/Audit Logs | Internal - Audit Data |

#### Role to Dataset Access Matrix

The diagram below visualizes the role-to-dataset access mapping defined in `catalog.rego`. All clinical roles share access to patient data (DS-001, DS-002) and reference data (DS-004, DS-005), but only ADMIN can access user management (DS-003) and audit logs (DS-006).

```mermaid
graph LR
    subgraph Roles
        ADMIN[ADMIN]
        DOC[DOCTOR]
        NUR[NURSE]
        FD[FRONT_DESK]
    end

    subgraph Datasets
        DS1[DS-001<br/>Patients]
        DS2[DS-002<br/>Visits]
        DS3[DS-003<br/>Users]
        DS4[DS-004<br/>Departments]
        DS5[DS-005<br/>Doctors]
        DS6[DS-006<br/>Audit]
    end

    ADMIN --> DS1
    ADMIN --> DS2
    ADMIN --> DS3
    ADMIN --> DS4
    ADMIN --> DS5
    ADMIN --> DS6

    DOC --> DS1
    DOC --> DS2
    DOC --> DS4
    DOC --> DS5

    NUR --> DS1
    NUR --> DS2
    NUR --> DS4
    NUR --> DS5

    FD --> DS1
    FD --> DS2
    FD --> DS4
    FD --> DS5
```

| Role | DS-001 | DS-002 | DS-003 | DS-004 | DS-005 | DS-006 |
|------|--------|--------|--------|--------|--------|--------|
| **ADMIN** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| **DOCTOR** | ✅ | ✅ | ❌ | ✅ | ✅ | ❌ |
| **NURSE** | ✅ | ✅ | ❌ | ✅ | ✅ | ❌ |
| **FRONT_DESK** | ✅ | ✅ | ❌ | ✅ | ✅ | ❌ |

#### Dataset to Purpose Matrix

| Dataset | REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY |
|---------|--------------|-----------|---------|-------|-----------|
| **DS-001** | ✅ | ✅ | ✅ | ❌ | ✅ |
| **DS-002** | ✅ | ✅ | ❌ | ❌ | ✅ |
| **DS-003** | ❌ | ❌ | ❌ | ✅ | ❌ |
| **DS-004** | ✅ | ✅ | ✅ | ❌ | ❌ |
| **DS-005** | ✅ | ✅ | ❌ | ❌ | ❌ |
| **DS-006** | ❌ | ❌ | ❌ | ✅ | ❌ |

### 3. Role-Based Access Control (rbac.rego)

Defines role hierarchy and fine-grained permissions.

#### Role Hierarchy

The diagram below shows the role inheritance hierarchy. ADMIN inherits permissions from all other roles, and DOCTOR inherits from NURSE. This means DOCTOR automatically has all NURSE capabilities, and ADMIN has the superset of all role permissions.

```mermaid
graph TD
    ADMIN[ADMIN] --> DOCTOR[DOCTOR]
    ADMIN --> NURSE_ADMIN[NURSE]
    ADMIN --> FD_ADMIN[FRONT_DESK]
    DOCTOR --> NURSE_DOC[NURSE]

    style ADMIN fill:#ff6b6b,color:#fff
    style DOCTOR fill:#4ecdc4,color:#fff
    style NURSE_DOC fill:#45b7d1,color:#fff
    style NURSE_ADMIN fill:#45b7d1,color:#fff
    style FD_ADMIN fill:#96ceb4,color:#fff
```

| Role | Inherits From |
|------|---------------|
| **ADMIN** | DOCTOR, NURSE, FRONT_DESK |
| **DOCTOR** | NURSE |
| **NURSE** | (none) |
| **FRONT_DESK** | (none) |

#### Row-Level Security

| Role | Resource | Row Filter |
|------|----------|------------|
| ADMIN | All | `1=1` (no filter) |
| Non-Admin | users | `id = '{user_id}'` (own record only) |
| Non-Admin | Others | `1=1` (no filter) |

### 4. Field-Level Governance (field_governance.rego)

Controls which fields users can view based on purpose and data sensitivity.

#### Field Sensitivity Classification (DS-001: Patients)

| Field | Sensitivity | Allowed Purposes |
|-------|-------------|------------------|
| `id` | LOW | All |
| `patient_id` | LOW | All |
| `full_name` | **HIGH** | REGISTRATION, TREATMENT, EMERGENCY |
| `date_of_birth` | **HIGH** | REGISTRATION, TREATMENT, EMERGENCY |
| `gender` | MEDIUM | REGISTRATION, TREATMENT |
| `phone` | **HIGH** | REGISTRATION, TREATMENT, EMERGENCY |
| `email` | MEDIUM | REGISTRATION, BILLING |
| `address` | **HIGH** | REGISTRATION, BILLING, EMERGENCY |
| `emergency_name` | **HIGH** | REGISTRATION, TREATMENT, EMERGENCY |
| `emergency_phone` | **HIGH** | REGISTRATION, TREATMENT, EMERGENCY |
| `created_at` | LOW | All |
| `updated_at` | LOW | All |

#### Field Sensitivity Classification (DS-002: Visits)

| Field | Sensitivity | Allowed Purposes |
|-------|-------------|------------------|
| `id` | LOW | All |
| `patient_id` | LOW | All |
| `visit_date` | LOW | All |
| `department_id` | LOW | All |
| `doctor_id` | LOW | All |
| `notes` | **HIGH** | TREATMENT, EMERGENCY |
| `created_at` | LOW | All |
| `updated_at` | LOW | All |

#### Data Masking Patterns

| Field | Mask Pattern |
|-------|--------------|
| `full_name` | `***` |
| `date_of_birth` | `****-**-**` |
| `phone` | `***-***-****` |
| `email` | `***@***` |
| `address` | `***` |
| `emergency_name` | `***` |
| `emergency_phone` | `***-***-****` |
| `notes` | `[REDACTED]` |

The flowchart below shows the field visibility decision tree implemented by `field_governance.rego`. ADMIN and EMERGENCY purposes bypass all masking. For other users, each field is checked: non-sensitive fields are always shown, while sensitive fields are only shown if the user's declared purpose is in the field's allowed purposes list. Otherwise, the appropriate mask pattern is applied (e.g., `***-***-****` for phone numbers).

```mermaid
flowchart TD
    A[Field Access Request] --> B{User Role = ADMIN?}
    B -->|Yes| SHOW[Show All Fields]
    B -->|No| C{Purpose = EMERGENCY?}
    C -->|Yes| SHOW
    C -->|No| D{Field Sensitive?}
    D -->|No| SHOW
    D -->|Yes| E{Purpose in Allowed?}
    E -->|Yes| SHOW
    E -->|No| MASK[Apply Mask Pattern]
```

### 5. Purpose-Based Access Control (purpose_access.rego)

Ensures data access is only allowed with a valid declared purpose.

#### Valid Purposes

| Purpose | Description | Allowed Actions |
|---------|-------------|-----------------|
| **REGISTRATION** | Patient intake and registration | CREATE, READ, UPDATE |
| **TREATMENT** | Clinical care and treatment | READ, UPDATE |
| **BILLING** | Billing and insurance | READ |
| **AUDIT** | Compliance and audit review | READ |
| **EMERGENCY** | Emergency override access | CREATE, READ, UPDATE, DELETE |

#### Role to Purpose Matrix

| Role | REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY |
|------|--------------|-----------|---------|-------|-----------|
| **ADMIN** | ✅ | ✅ | ✅ | ✅ | ✅ |
| **DOCTOR** | ❌ | ✅ | ❌ | ❌ | ✅ |
| **NURSE** | ❌ | ✅ | ❌ | ❌ | ✅ |
| **FRONT_DESK** | ✅ | ❌ | ❌ | ❌ | ✅ |

#### Purpose Rate Limits

| Purpose | Max Records per Query |
|---------|----------------------|
| BILLING | 100 |
| AUDIT | 500 |
| EMERGENCY | 1000 |
| Others | 1000 (default) |

#### Enhanced Logging Purposes

- `EMERGENCY` - All access logged with justification
- `AUDIT` - All access logged for compliance

### 6. Obligation Enforcement (obligations.rego)

Defines and enforces data governance obligations.

#### Obligation Definitions

| ID | Name | Trigger | Action | Enforcement Point |
|----|------|---------|--------|-------------------|
| **OBL-001** | Emergency Access Justification | EMERGENCY purpose used | Log justification reason | Policy Enforcement Point |
| **OBL-002** | PHI Access Logging | PHI data accessed | Record access in audit log | Policy Enforcement Point |
| **OBL-003** | Data Export Notification | Patient data exported | Notify compliance officer | Business Layer |
| **OBL-004** | Session Timeout | Session > 15 minutes | Force logout and clear cache | Frontend |
| **OBL-005** | Account Lockout | Failed logins > 3 | Lock account temporarily | Auth Service |

The flowchart below shows the obligation evaluation chain. The system checks obligations in order: first OBL-001 (emergency justification), then OBL-002 (PHI audit logging), then OBL-003 (export notification). Each unsatisfied obligation blocks the request. Only when all applicable obligations are satisfied does the system allow access to proceed.

```mermaid
flowchart TD
    A[Data Access Request] --> B{Emergency Access?}
    B -->|Yes| C{Justification Provided?}
    C -->|No| DENY[Deny - OBL-001 Unsatisfied]
    C -->|Yes| D{Length > 10 chars?}
    D -->|No| DENY
    D -->|Yes| PHI
    B -->|No| PHI{PHI Data?}
    PHI -->|Yes| E{Audit Logging Enabled?}
    E -->|No| DENY2[Deny - OBL-002 Unsatisfied]
    E -->|Yes| EXPORT
    PHI -->|No| EXPORT{Export Action?}
    EXPORT -->|Yes| F{Compliance Notified?}
    F -->|No| DENY3[Deny - OBL-003 Unsatisfied]
    F -->|Yes| ALLOW[Allow Access]
    EXPORT -->|No| ALLOW
```

#### Obligation Enforcement Rules

1. **Emergency Access (OBL-001)**
   - Justification must be provided
   - Minimum 10 characters required
   - Logged for compliance review

2. **PHI Access (OBL-002)**
   - Audit logging must be enabled
   - Access details recorded: user, dataset, action, purpose, timestamp, fields

3. **Data Export (OBL-003)**
   - Compliance officer must be notified
   - Notification sent to: `compliance@hospital.example.com`

4. **Session Management (OBL-004)**
   - Session timeout: 15 minutes (900 seconds)
   - Auto-logout on expiry

5. **Account Security (OBL-005)**
   - Lockout after: 3 failed attempts
   - Lockout duration: 5 minutes (300 seconds)

---

## OPA Testing

You can test OPA policies directly at `http://localhost:8181` using the queries and JSON inputs below. Each test case provides a query path, input JSON, and expected result. This is useful for verifying policy behavior during development without running the full application stack.

### 1. RBAC Decision

**Query Path:** `data.rbac.decision`

**Input Data (JSON):**
```json
{
  "user": {
    "id": "U001",
    "role": "FRONT_DESK",
    "authenticated": true
  },
  "resource": "patients",
  "action": "create"
}
```

### 2. API Authorization

**Query Path:** `data.api.allow_request`

**Input - FRONT_DESK CREATE (allowed):**
```json
{
  "user": {
    "id": "U001",
    "role": "FRONT_DESK",
    "authenticated": true
  },
  "resource": "patients",
  "action": "CREATE"
}
```

**Input - FRONT_DESK DELETE (denied):**
```json
{
  "user": {
    "id": "U001",
    "role": "FRONT_DESK",
    "authenticated": true
  },
  "resource": "patients",
  "action": "DELETE"
}
```

### 3. Dataset Catalog Access

**Query Path:** `data.catalog.allow_dataset_access`

**Input Data (JSON):**
```json
{
  "user": {
    "id": "U001",
    "role": "NURSE",
    "authenticated": true
  },
  "dataset_id": "DS-001",
  "purpose": "TREATMENT",
  "action": "READ"
}
```

### 4. Field Visibility

**Query Path:** `data.field.visible_fields`

**Input Data (JSON):**
```json
{
  "user": {
    "id": "U001",
    "role": "NURSE"
  },
  "purpose": "BILLING",
  "dataset_id": "DS-001"
}
```

### 5. Purpose Access

**Query Path:** `data.purpose.allow_with_purpose`

**Input Data (JSON):**
```json
{
  "user": {
    "role": "FRONT_DESK",
    "authenticated": true
  },
  "purpose": "REGISTRATION",
  "action": "CREATE"
}
```

### 6. Obligation Enforcement

**Query Path:** `data.obligations.enforcement_response`

**Input - Emergency WITHOUT justification (denied):**
```json
{
  "user": {
    "id": "U001",
    "role": "NURSE"
  },
  "purpose": "EMERGENCY",
  "justification": "",
  "dataset_classification": "PHI",
  "action": "READ",
  "audit_log_enabled": true
}
```

**Input - Emergency WITH justification (allowed):**
```json
{
  "user": {
    "id": "U001",
    "role": "NURSE"
  },
  "purpose": "EMERGENCY",
  "justification": "Patient cardiac arrest - immediate access required",
  "dataset_classification": "PHI",
  "action": "READ",
  "audit_log_enabled": true
}
```

### OPA Test Quick Reference

| Test Case | Query | Role | Action | Expected |
|-----------|-------|------|--------|----------|
| FRONT_DESK creates patient | `data.api.allow_request` | FRONT_DESK | CREATE | `true` |
| FRONT_DESK deletes patient | `data.api.allow_request` | FRONT_DESK | DELETE | `false` |
| NURSE reads patient | `data.api.allow_request` | NURSE | READ | `true` |
| NURSE creates patient | `data.api.allow_request` | NURSE | CREATE | `false` |
| DOCTOR updates visit | `data.api.allow_request` | DOCTOR | UPDATE | `true` |
| ADMIN deletes patient | `data.api.allow_request` | ADMIN | DELETE | `true` |
| Emergency no justification | `data.obligations.enforcement_response` | any | READ | `all_satisfied: false` |

### OPA CLI Commands

```bash
# Health check
curl http://localhost:8181/health

# List all policies
curl http://localhost:8181/v1/policies

# Test RBAC via curl
curl -X POST http://localhost:8181/v1/data/rbac/decision \
  -H "Content-Type: application/json" \
  -d '{
    "input": {
      "user": {"id": "U001", "role": "FRONT_DESK", "authenticated": true},
      "resource": "patients",
      "action": "create"
    }
  }'
```

---

## Policy Enforcement Points (PEP)

The system implements a layered security architecture with multiple Policy Enforcement Points that work together to provide defense-in-depth authorization.

### PEP Architecture Overview

The diagram below shows the complete four-layer PEP architecture. A request flows top-to-bottom through PEP-1 (authentication), PEP-2 (API authorization via OPA), PEP-3 (field-level filtering via OPA), and PEP-4 (obligation enforcement). Each layer can independently reject the request with an appropriate HTTP status code (401, 403, or 428), creating defense-in-depth.

```mermaid
flowchart TB
    subgraph "Client Request Flow"
        REQ[HTTP Request] --> PEP1
    end

    subgraph "PEP-1: Authentication Layer"
        PEP1[JwtAuthenticationFilter]
        PEP1 --> |Valid JWT| PEP2
        PEP1 --> |Invalid/Missing| DENY1[401 Unauthorized]
    end

    subgraph "PEP-2: API Gateway Authorization"
        PEP2[PolicyEnforcementFilter]
        PEP2 --> |Query| OPA[OPA Engine]
        OPA --> |Allow| PEP3
        OPA --> |Deny| DENY2[403 Forbidden]
    end

    subgraph "PEP-3: Field-Level Filtering"
        PEP3[FieldFilteringAspect]
        PEP3 --> |Query Fields| OPA
        PEP3 --> SVC[Business Service]
    end

    subgraph "PEP-4: Obligation Enforcement"
        SVC --> PEP4[ObligationEnforcer]
        PEP4 --> |Check| OBL[(Obligation Store)]
        PEP4 --> |Satisfied| RESP[Response]
        PEP4 --> |Unsatisfied| DENY3[428 Precondition Required]
    end
```

### PEP-1: JWT Authentication Filter

**Location**: `security/JwtAuthenticationFilter.java`

**Purpose**: Validates JWT tokens and establishes user identity in the security context.

| Aspect | Details |
|--------|---------|
| **Order** | 1 (First in filter chain) |
| **Trigger** | Every incoming HTTP request |
| **Validates** | JWT token signature, expiration, claims |
| **Extracts** | User ID, Username, Role |
| **Output** | `UserPrincipal` in `SecurityContext` |
| **Failure** | Passes through (handled by Spring Security) |

The sequence diagram below shows PEP-1's internal flow. The filter extracts the Bearer token from the Authorization header, delegates validation to `JwtProvider`, and on success extracts user claims (ID, username, role) to populate the Spring `SecurityContext`. If the token is invalid, the request continues unauthenticated and Spring Security handles the rejection downstream.

```mermaid
sequenceDiagram
    participant C as Client
    participant JF as JwtAuthFilter
    participant JP as JwtProvider
    participant SC as SecurityContext

    C->>JF: Request + Authorization Header
    JF->>JF: Extract Bearer Token
    JF->>JP: validateToken(jwt)
    alt Valid Token
        JP-->>JF: true
        JF->>JP: getUserId, getUsername, getRole
        JP-->>JF: User Claims
        JF->>SC: Set Authentication
        JF-->>C: Continue to PEP-2
    else Invalid Token
        JP-->>JF: false
        JF-->>C: Continue (unauthenticated)
    end
```

### PEP-2: Policy Enforcement Filter

**Location**: `security/PolicyEnforcementFilter.java`

**Purpose**: API gateway-level authorization via OPA policy evaluation.

| Aspect | Details |
|--------|---------|
| **Order** | 2 (After authentication) |
| **Trigger** | Authenticated requests to protected endpoints |
| **Input** | User context, resource, action, purpose |
| **Policy Package** | `api.allow_request` |
| **Output** | Allow/Deny decision + reason |
| **Failure** | 403 Forbidden with JSON error |

#### Resource to Dataset Mapping

| Resource | Dataset ID | Description |
|----------|-----------|-------------|
| `/patients/*` | DS-001 | Patient Demographics |
| `/visits/*` | DS-002 | Visit Records |
| `/users/*` | DS-003 | User Management |
| `/departments/*` | DS-004 | Departments |
| `/doctors/*` | DS-005 | Doctors |
| `/compliance/*` | DS-006 | Audit/Compliance |

#### HTTP Method to Action Mapping

| HTTP Method | OPA Action |
|-------------|------------|
| GET | READ |
| POST | CREATE |
| PUT | UPDATE |
| DELETE | DELETE |

#### Skipped Endpoints

These endpoints bypass policy checks:
- `/auth/*` - Authentication endpoints
- `/departments` - Reference data (read-only)
- `/doctors` - Reference data (read-only)
- `/actuator/*` - Health/metrics
- `/swagger*`, `/api-docs` - Documentation

The sequence diagram below shows PEP-2's internal flow. The filter extracts the resource, action, and `X-Access-Purpose` header, maps the resource to a dataset ID, and calls `PolicyService` which queries OPA's `api.allow_request` endpoint. The OPA response includes a boolean decision and a human-readable reason. If denied, a structured 403 JSON error is returned.

```mermaid
sequenceDiagram
    participant C as Client
    participant PEF as PolicyEnforcementFilter
    participant PS as PolicyService
    participant OPA as OPA Engine

    C->>PEF: Request (authenticated)
    PEF->>PEF: Extract resource, action
    PEF->>PEF: Map resource to dataset
    PEF->>PEF: Get X-Access-Purpose header
    PEF->>PS: evaluateAccess(user, resource, action, purpose, dataset)
    PS->>OPA: POST /v1/data/api/allow_request
    OPA-->>PS: {result: true/false, reason: "..."}
    PS-->>PEF: PolicyDecision

    alt Allowed
        PEF->>PEF: Set request attributes
        PEF-->>C: Continue to Controller
    else Denied
        PEF-->>C: 403 {error: {code, message}}
    end
```

### PEP-3: Field-Level Filtering Aspect

**Location**: `security/FieldFilteringAspect.java`

**Purpose**: Filters or masks sensitive fields in API responses based on purpose and role.

| Aspect | Details |
|--------|---------|
| **Type** | Spring AOP @Around Aspect |
| **Trigger** | @GetMapping in controller package |
| **Input** | Response body, purpose, dataset |
| **Policy Package** | `field.visible_fields` |
| **Output** | Filtered/masked response |

#### Sensitive Fields

| Field Name | Mask Pattern | Classification |
|------------|--------------|----------------|
| `fullName` / `full_name` | `***` | HIGH |
| `dateOfBirth` / `date_of_birth` | `****-**-**` | HIGH |
| `phone` | `***-***-****` | HIGH |
| `email` | `***@***` | MEDIUM |
| `address` | `***` | HIGH |
| `emergencyContactName` | `***` | HIGH |
| `emergencyContactPhone` | `***-***-****` | HIGH |

The flowchart below details PEP-3's response filtering logic. The Spring AOP aspect intercepts controller responses, queries OPA for the list of visible fields based on role and purpose, then iterates through the response body (handling both single objects and arrays). For each sensitive field not in the visible list, the corresponding mask pattern is applied before the response is returned to the client.

```mermaid
flowchart TD
    A[Controller Response] --> B[FieldFilteringAspect]
    B --> C{Get Purpose & Dataset}
    C --> D[Query OPA for visible fields]
    D --> E{Response Type?}

    E -->|ResponseEntity| F[Extract Body]
    E -->|Plain Object| G[Process Directly]

    F --> H{Is Array?}
    G --> H

    H -->|Yes| I[Filter Each Element]
    H -->|No| J[Filter Single Object]

    I --> K[Check Each Field]
    J --> K

    K --> L{Field Sensitive?}
    L -->|No| M[Keep Original]
    L -->|Yes| N{In Visible List?}
    N -->|Yes| M
    N -->|No| O[Apply Mask Pattern]

    M --> P[Return Filtered Response]
    O --> P
```

### PEP-4: Obligation Enforcer

**Location**: `security/ObligationEnforcer.java`

**Purpose**: Enforces data governance obligations before allowing operations to complete.

| Aspect | Details |
|--------|---------|
| **Type** | Service Component |
| **Trigger** | Called by business services |
| **Input** | User ID, entity context, purpose |
| **Storage** | `obligations` table |
| **Failure** | 428 Precondition Required |

#### Obligation Types Enforced

| Obligation | Trigger | Enforcement |
|------------|---------|-------------|
| **OBL-001** | Emergency access | Require justification (≥10 chars) |
| **OBL-002** | PHI data access | Auto-log access details |
| **OBL-003** | Data export | Create pending notification |

The sequence diagram below shows PEP-4's obligation enforcement for emergency access. When the business service calls the ObligationEnforcer with EMERGENCY purpose, the enforcer validates that the justification text meets the minimum length requirement (10 characters). If too short, an exception is thrown (428 Precondition Required). If valid, the obligation is recorded in the database as satisfied for audit compliance.

```mermaid
sequenceDiagram
    participant SVC as Business Service
    participant OE as ObligationEnforcer
    participant OS as ObligationService
    participant DB as Obligation Store

    SVC->>OE: enforceEmergencyJustification(user, patient, purpose, justification)

    alt Purpose = EMERGENCY
        OE->>OE: Check justification length
        alt Justification < 10 chars
            OE-->>SVC: throw ObligationNotSatisfiedException
        else Justification OK
            OE->>OS: recordEmergencyAccess()
            OS->>DB: Save satisfied obligation
            OS-->>OE: Obligation recorded
            OE-->>SVC: Continue
        end
    else Not Emergency
        OE-->>SVC: Continue (no obligation)
    end
```

### PEP Execution Order

The diagram below shows the linear execution order of all four PEPs across three phases. In the Request Phase, PEP-1 and PEP-2 run sequentially to authenticate and authorize. In the Business Phase, the controller, service, and PEP-4 (obligations) execute. In the Response Phase, PEP-3 filters fields before the response is returned to the client.

```mermaid
graph LR
    subgraph "Request Phase"
        A[Request] --> B[PEP-1<br/>JWT Auth]
        B --> C[PEP-2<br/>API Gateway]
        C --> D[Controller]
    end

    subgraph "Business Phase"
        D --> E[Service]
        E --> F[PEP-4<br/>Obligations]
        F --> G[Repository]
    end

    subgraph "Response Phase"
        G --> H[PEP-3<br/>Field Filter]
        H --> I[Response]
    end

    style B fill:#e74c3c,color:#fff
    style C fill:#3498db,color:#fff
    style F fill:#9b59b6,color:#fff
    style H fill:#27ae60,color:#fff
```

### PEP Integration Summary

| PEP | Layer | Java Class | OPA Package | HTTP Status on Deny |
|-----|-------|------------|-------------|---------------------|
| **PEP-1** | Authentication | `JwtAuthenticationFilter` | N/A | 401 Unauthorized |
| **PEP-2** | Authorization | `PolicyEnforcementFilter` | `api` | 403 Forbidden |
| **PEP-3** | Data Filtering | `FieldFilteringAspect` | `field` | N/A (masks data) |
| **PEP-4** | Obligations | `ObligationEnforcer` | `obligations` | 428 Precondition Required |

### OPA Communication Protocol

The PEP layers communicate with OPA via HTTP REST calls through two components.

#### OpaConfig (`config/OpaConfig.java`)

Reads OPA connection settings from `application.yml` and constructs endpoint URLs:

| Property | Default | Description |
| -------- | ------- | ----------- |
| `opa.url` | `http://localhost:8181` | OPA server base URL |
| `opa.policy-path` | `/v1/data` | OPA Data API path |
| `opa.timeout` | `5000` | HTTP timeout in milliseconds |

URL construction example: `buildPolicyUrl("api/allow_request")` produces:

```text
http://localhost:8181/v1/data/api/allow_request
```

#### PolicyService (`service/PolicyService.java`)

The HTTP client that sends JSON payloads to OPA and parses responses. Uses Spring's `RestTemplate`.

**PEP-2 Request** via `evaluateAccess()`:

```json
POST http://localhost:8181/v1/data/api/allow_request

{
  "input": {
    "user": {
      "id": "a1000000-0000-0000-0000-000000000002",
      "role": "FRONT_DESK",
      "authenticated": true
    },
    "resource": "patients",
    "action": "CREATE",
    "purpose": "REGISTRATION",
    "dataset_id": "DS-001"
  }
}
```

**OPA Response**:

```json
{ "result": true }
```

**PEP-3 Request** via `getVisibleFields()`:

```json
POST http://localhost:8181/v1/data/field/visible_fields

{
  "input": {
    "role": "NURSE",
    "purpose": "TREATMENT",
    "dataset_id": "DS-001"
  }
}
```

**OPA Response** (array of visible field names):

```json
{ "result": ["id", "patient_id", "full_name", "date_of_birth", "phone", "emergency_name", "emergency_phone", "created_at", "updated_at"] }
```

The sequence diagram below shows how `PolicyService` mediates between the PEP filters and the OPA engine. `OpaConfig` provides URL construction, `PolicyService` builds the JSON payload and sends it via `RestTemplate`, and the OPA response is parsed and returned to the calling PEP layer.

```mermaid
sequenceDiagram
    participant PEP as PEP-2 or PEP-3
    participant PS as PolicyService
    participant OC as OpaConfig
    participant RT as RestTemplate
    participant OPA as OPA Engine

    PEP->>PS: evaluateAccess() or getVisibleFields()
    PS->>OC: buildPolicyUrl(package)
    OC-->>PS: http://localhost:8181/v1/data/{package}
    PS->>PS: Build JSON {"input": {...}}
    PS->>RT: POST(url, json)
    RT->>OPA: HTTP POST
    OPA-->>RT: {"result": ...}
    RT-->>PS: Response body
    PS->>PS: Parse result
    PS->>PS: Log decision to PolicyDecisionLog
    PS-->>PEP: PolicyDecision or List<String>
```

#### Error Handling

| Scenario | Behavior | HTTP Status |
| -------- | -------- | ----------- |
| OPA returns deny | Request rejected | 403 Forbidden |
| OPA unreachable | Fail-open (dev default) | Request allowed |
| OPA returns error | Request rejected | 403 Forbidden |
| OPA response parse error | Request rejected | 500 Internal Server Error |

> **Production Note:** The current implementation fails open when OPA is unavailable (allows the request by default). Production deployments should change this to fail-closed by modifying `PolicyService.evaluateAccess()` to return `new PolicyDecision(false, ...)` in the `RestClientException` catch block.

#### Policy Decision Logging

Every OPA query is recorded in the `policy_decision_logs` table for audit and performance analysis:

| Field | Type | Description |
| ----- | ---- | ----------- |
| `user_id` | UUID | User who triggered the query |
| `policy_query` | VARCHAR | OPA endpoint queried (e.g., `api/allow_request`) |
| `input_hash` | VARCHAR | SHA-256 hash of the input JSON (raw input not stored for privacy) |
| `decision` | BOOLEAN | Allow/deny result |
| `reason` | VARCHAR | Human-readable denial reason |
| `dataset_id` | VARCHAR | Target dataset (e.g., DS-001) |
| `purpose` | VARCHAR | Declared access purpose |
| `latency_ms` | INTEGER | OPA round-trip time in milliseconds |
| `timestamp` | TIMESTAMP | When the decision was made |

### Request Headers

| Header | Required | Description | Example |
|--------|----------|-------------|---------|
| `Authorization` | Yes | JWT Bearer token | `Bearer eyJhbG...` |
| `X-Access-Purpose` | No* | Declared access purpose | `REGISTRATION`, `TREATMENT` |
| `X-Emergency-Justification` | Conditional | Required for EMERGENCY purpose | `Patient cardiac arrest...` |

*Defaults to `REGISTRATION` if not provided.

---

### Role Permissions

The diagram below provides a quick visual reference for role-to-resource permissions. ADMIN has full CRUD on all resources, while clinical roles (DOCTOR, NURSE) can read patients and read/update visits. FRONT_DESK can create, read, and update patients and create/read visits but cannot modify visit notes (that's reserved for clinical staff).

```mermaid
graph LR
    subgraph Roles
        ADMIN[ADMIN]
        DOCTOR[DOCTOR]
        NURSE[NURSE]
        FD[FRONT_DESK]
    end

    subgraph Resources
        PAT[Patients]
        VIS[Visits]
        USR[Users]
        AUD[Audit]
    end

    ADMIN -->|CRUD| PAT
    ADMIN -->|CRUD| VIS
    ADMIN -->|CRUD| USR
    ADMIN -->|Read| AUD

    DOCTOR -->|Read| PAT
    DOCTOR -->|Read/Update| VIS

    NURSE -->|Read| PAT
    NURSE -->|Read/Update| VIS

    FD -->|Create/Read/Update| PAT
    FD -->|Create/Read| VIS
```

### Purpose-Based Access

| Purpose | Allowed Actions | Datasets |
|---------|-----------------|----------|
| REGISTRATION | CREATE, READ, UPDATE | Patients, Visits, Departments, Doctors |
| TREATMENT | READ, UPDATE | Patients, Visits |
| BILLING | READ | Patients, Departments |
| AUDIT | READ | Audit Logs, Policy Logs |
| EMERGENCY | CREATE, READ, UPDATE, DELETE | All (with justification) |

### Data Catalog

| Dataset ID | Description | Allowed Purposes |
|------------|-------------|------------------|
| DS-001 | Patient Demographics | REGISTRATION, TREATMENT, BILLING, EMERGENCY |
| DS-002 | Visit Records | REGISTRATION, TREATMENT, EMERGENCY |
| DS-003 | User Management | AUDIT |
| DS-004 | Departments | REGISTRATION, TREATMENT, BILLING |
| DS-005 | Doctors | REGISTRATION, TREATMENT |
| DS-006 | Compliance/Audit | AUDIT |

---

## Authentication & Authorization

### Authentication Flow

The sequence diagram below details the login process. The user submits credentials through the React frontend, which calls the backend's `/auth/login` endpoint. The backend verifies the password using BCrypt. On success, a JWT with a 15-minute expiry is generated and returned. On failure, the failed attempt counter is incremented, and after 3 consecutive failures, the account is locked for 5 minutes to prevent brute-force attacks.

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant API as Backend
    participant DB as PostgreSQL

    U->>FE: Enter credentials
    FE->>API: POST /auth/login
    API->>DB: Find user by username
    DB-->>API: User record
    API->>API: Verify password (BCrypt)
    alt Valid credentials
        API->>API: Generate JWT (15 min expiry)
        API-->>FE: {token, expiresIn, user}
        FE->>FE: Store in localStorage
        FE-->>U: Redirect to dashboard
    else Invalid credentials
        API->>API: Increment failed attempts
        alt 3+ failures
            API->>DB: Lock account (5 min)
        end
        API-->>FE: 401 Unauthorized
        FE-->>U: Show error
    end
```

### JWT Token Structure

```json
{
  "sub": "user-uuid",
  "username": "admin",
  "role": "ADMIN",
  "iat": 1234567890,
  "exp": 1234568790
}
```

### Security Features

| Feature | Description |
|---------|-------------|
| Password Hashing | BCrypt with salt |
| Account Lockout | 3 failed attempts = 5 min lockout |
| JWT Expiration | 15 minutes (configurable) |
| CORS | Configured for allowed origins |
| HTTPS | Recommended for production |

---

## Configuration

All configuration values use environment-based overrides for production deployment. The defaults below are for local development. Sensitive values like `JWT_SECRET` and database credentials should be provided via environment variables in production.

### Backend (application.yml)

```yaml
server:
  port: 8096
  servlet:
    context-path: /api

spring:
  datasource:
    url: jdbc:postgresql://localhost:5434/patient_registration
    username: hospital_app
    password: dev_password_123

jwt:
  secret: ${JWT_SECRET:your-256-bit-secret}
  expiration: 900  # 15 minutes

opa:
  url: http://localhost:8181
  policy-path: /v1/data
  timeout: 5000
```

### Frontend (.env.local)

```env
VITE_API_URL=http://localhost:8096/api
```

### Docker Compose

```yaml
services:
  postgres:
    image: postgres:15-alpine
    ports:
      - "5434:5432"
    environment:
      POSTGRES_DB: patient_registration
      POSTGRES_USER: hospital_app
      POSTGRES_PASSWORD: dev_password_123

  opa:
    image: openpolicyagent/opa:latest
    ports:
      - "8181:8181"
    volumes:
      - ./opa/policies:/policies
    command: ["run", "--server", "--addr=:8181", "/policies"]
```

---

## Project Structure

The project follows a clean separation between backend, frontend, and policy layers. The backend is a standard Maven/Spring Boot project, the frontend is a Vite/React application, and OPA policies are stored as standalone Rego files mounted into the OPA container via Docker Compose.

```text
patient_registration_system/
├── backend/
│   └── src/main/java/com/hospital/registration/
│       ├── config/          # Security, OPA configuration
│       ├── controller/      # REST controllers
│       ├── dto/             # Request/Response DTOs
│       ├── exception/       # Custom exceptions
│       ├── model/           # JPA entities
│       ├── repository/      # Data access
│       ├── security/        # JWT, filters
│       └── service/         # Business logic
├── frontend/
│   └── src/
│       ├── components/      # React components
│       ├── context/         # React contexts
│       ├── hooks/           # Custom hooks
│       ├── pages/           # Page components
│       ├── services/        # API services
│       └── types/           # TypeScript types
├── opa/
│   └── policies/            # Rego policy files
├── docker-compose.yml
├── start.sh
└── stop.sh
```

---

## License

This project is proprietary software for hospital patient registration management. All rights reserved.

---

## Support

For issues, bug reports, and feature requests, please contact the system administrator or open an issue in the project repository.
