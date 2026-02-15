# Implementation Plan: Authorization Enforcement for Authenticated Users

**Branch**: `001-patient-registration` | **Date**: 2026-02-07 | **Spec**: [spec.md](./spec.md)
**Input**: Solve 'authenticated user doing unauthorized activity' and 'authenticated user viewing unauthorized data' for both UI and API

**Note**: This plan addresses the gap between authentication (who you are) and authorization (what you can do).

## Summary

Implement comprehensive authorization enforcement using OPA (Open Policy Agent) to prevent authenticated users from:
1. **Unauthorized Activity**: Performing actions not permitted by their role (e.g., FRONT_DESK deleting patients)
2. **Unauthorized Data Access**: Viewing data they shouldn't see (e.g., sensitive fields without proper purpose)

This is achieved through **Policy Enforcement Points (PEPs)** at both API and UI layers.

## Technical Context

**Language/Version**: Java 17 (Backend), TypeScript 5.x (Frontend)
**Primary Dependencies**: Spring Boot 3.2.2, React 18, Open Policy Agent 0.60+
**Storage**: PostgreSQL 15 with JSONB for audit logs
**Testing**: JUnit 5, Jest, OPA test framework
**Target Platform**: Web application (Desktop browsers)
**Project Type**: Web (separate backend/ and frontend/ directories)
**Performance Goals**: <50ms policy decision latency, <2s search response
**Constraints**: 15-minute session timeout, HIPAA-compliant data handling
**Scale/Scope**: 50 concurrent users, 6 datasets, 4 roles

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Status | Evidence |
|-----------|--------|----------|
| **I. API-First Design** | PASS | OPA policies queried via REST API (`/v1/data/{policy}`) |
| **II. Test Coverage** | PASS | OPA policy tests in Rego, contract tests for PEP filters |
| **III. Security Fundamentals** | PASS | Role-based + Purpose-based access control, parameterized queries |
| **Technology Constraints** | PASS | Backend/Frontend separation, RESTful JSON APIs, env-based config |
| **Development Workflow** | PASS | Feature branch, test suite required |

**Gate Status**: PASSED - All constitutional requirements satisfied.

## Project Structure

### Documentation (this feature)

```text
specs/001-patient-registration/
├── plan.md              # This file
├── research.md          # Phase 0 output (complete)
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   └── policies/        # OPA Rego policy contracts
└── tasks.md             # Phase 2 output
```

### Source Code (repository root)

```text
backend/
├── src/main/java/com/hospital/registration/
│   ├── config/           # OPA client configuration
│   ├── security/         # PEP implementations
│   │   ├── JwtAuthenticationFilter.java    # PEP-1: Authentication
│   │   ├── PolicyEnforcementFilter.java    # PEP-2: API Authorization
│   │   ├── FieldFilteringAspect.java       # PEP-3: Field Filtering
│   │   └── ObligationEnforcer.java         # PEP-4: Obligation Enforcement
│   ├── service/
│   │   ├── PolicyService.java              # OPA client
│   │   └── ObligationService.java          # Obligation management
│   └── exception/
│       └── PolicyViolationException.java   # Authorization errors
└── src/test/java/
    └── security/         # PEP unit/integration tests

frontend/
├── src/
│   ├── context/
│   │   ├── AuthContext.tsx      # Authentication state
│   │   └── PolicyContext.tsx    # PEP-1: UI Authorization
│   ├── hooks/
│   │   └── usePolicy.ts         # Policy query hooks
│   ├── components/
│   │   └── ProtectedRoute.tsx   # Route-level authorization
│   └── services/
│       └── policyService.ts     # OPA API client
└── src/tests/
    └── policy/           # UI authorization tests

opa/
├── policies/
│   ├── authz.rego            # API authorization rules
│   ├── catalog.rego          # Data catalog access rules
│   ├── rbac.rego             # Role-based permissions
│   ├── field_governance.rego # Field-level filtering
│   ├── obligations.rego      # Obligation enforcement
│   └── purpose_access.rego   # Purpose-based access
└── tests/
    └── *_test.rego           # Policy tests
```

**Structure Decision**: Web application with OPA sidecar for policy decisions.

## Authorization Architecture

### Problem Statement

```mermaid
flowchart LR
    subgraph "The Problem"
        A[Authenticated User] --> B{Has JWT Token}
        B -->|Yes| C[Can Access Everything?]
        C -->|Without PEPs| D[YES - Security Gap!]
    end

    subgraph "The Solution"
        E[Authenticated User] --> F{Has JWT Token}
        F -->|Yes| G[PEP-1: Check UI Visibility]
        G --> H[PEP-2: Check API Permission]
        H --> I[PEP-3: Filter Sensitive Fields]
        I --> J[PEP-4: Enforce Obligations]
        J --> K[Authorized Access Only]
    end
```

### Policy Enforcement Point (PEP) Architecture

```mermaid
flowchart TB
    subgraph "Client Layer"
        UI[React Frontend]
        PEP1[PEP-1: PolicyContext<br/>UI Element Visibility]
    end

    subgraph "API Layer"
        PEP2[PEP-2: PolicyEnforcementFilter<br/>Request Authorization]
        PEP3[PEP-3: FieldFilteringAspect<br/>Response Field Masking]
        PEP4[PEP-4: ObligationEnforcer<br/>Obligation Checks]
        SVC[Business Services]
    end

    subgraph "Policy Layer"
        OPA[OPA Engine]
        AUTHZ[authz.rego]
        CATALOG[catalog.rego]
        RBAC[rbac.rego]
        FIELD[field_governance.rego]
        OBL[obligations.rego]
    end

    subgraph "Data Layer"
        DB[(PostgreSQL)]
    end

    UI --> PEP1
    PEP1 -->|Query| OPA
    UI -->|API Request| PEP2
    PEP2 -->|Query| OPA
    PEP2 --> SVC
    SVC --> PEP4
    PEP4 --> DB
    DB --> PEP3
    PEP3 -->|Query| OPA
    PEP3 --> UI

    OPA --> AUTHZ
    OPA --> CATALOG
    OPA --> RBAC
    OPA --> FIELD
    OPA --> OBL
```

## Implementation Layers

### Layer 1: API Authorization (PEP-2)

**Problem Solved**: Authenticated user performing unauthorized actions

| Role | patients | visits | users | compliance |
|------|----------|--------|-------|------------|
| FRONT_DESK | CREATE, READ, UPDATE | CREATE, READ | - | READ |
| NURSE | READ | READ, UPDATE | - | READ |
| DOCTOR | READ | READ, UPDATE | - | READ |
| ADMIN | CRUD | CRUD | CRUD | READ |

**Implementation**: `PolicyEnforcementFilter.java` intercepts all requests and queries OPA.

### Layer 2: Data Visibility (PEP-3)

**Problem Solved**: Authenticated user viewing unauthorized data

| Field | Sensitivity | REGISTRATION | TREATMENT | BILLING |
|-------|-------------|--------------|-----------|---------|
| full_name | HIGH | VISIBLE | VISIBLE | MASKED |
| date_of_birth | HIGH | VISIBLE | VISIBLE | MASKED |
| phone | HIGH | VISIBLE | VISIBLE | MASKED |
| email | MEDIUM | VISIBLE | MASKED | VISIBLE |
| address | HIGH | VISIBLE | MASKED | VISIBLE |

**Implementation**: `FieldFilteringAspect.java` masks sensitive fields based on purpose.

### Layer 3: UI Authorization (PEP-1)

**Problem Solved**: Showing UI elements user cannot use

| Component | FRONT_DESK | NURSE | DOCTOR | ADMIN |
|-----------|------------|-------|--------|-------|
| Register Patient Button | VISIBLE | HIDDEN | HIDDEN | VISIBLE |
| Delete Patient Button | HIDDEN | HIDDEN | HIDDEN | VISIBLE |
| View Audit Logs | HIDDEN | HIDDEN | HIDDEN | VISIBLE |
| Update Visit Notes | VISIBLE | VISIBLE | VISIBLE | VISIBLE |

**Implementation**: `PolicyContext.tsx` queries OPA for component visibility.

### Layer 4: Obligation Enforcement (PEP-4)

**Problem Solved**: Actions without required justification

| Obligation | Trigger | Requirement |
|------------|---------|-------------|
| OBL-001 | Emergency access | Justification text (10+ chars) |
| OBL-002 | PHI data access | Audit log entry |
| OBL-003 | Data export | Compliance notification |

**Implementation**: `ObligationEnforcer.java` checks obligations before data access.

## Request Flow

```mermaid
sequenceDiagram
    participant U as User
    participant UI as Frontend
    participant PEP1 as PEP-1 (PolicyContext)
    participant API as Backend API
    participant PEP2 as PEP-2 (PolicyFilter)
    participant PEP3 as PEP-3 (FieldAspect)
    participant PEP4 as PEP-4 (Obligations)
    participant OPA as OPA Engine
    participant DB as Database

    U->>UI: Login
    UI->>API: POST /auth/login
    API-->>UI: JWT Token + User Info

    U->>UI: View Patients
    UI->>PEP1: Can show patient list?
    PEP1->>OPA: Query ui.allowed_components
    OPA-->>PEP1: {patients_list: true, delete_btn: false}
    PEP1-->>UI: Render with permissions

    UI->>API: GET /patients (with X-Access-Purpose: REGISTRATION)
    API->>PEP2: Check authorization
    PEP2->>OPA: Query api.allow_request
    OPA-->>PEP2: {allowed: true}
    PEP2->>PEP4: Check obligations
    PEP4-->>PEP2: No pending obligations
    PEP2->>DB: Fetch patients
    DB-->>PEP3: Patient data
    PEP3->>OPA: Query field.visible_fields
    OPA-->>PEP3: {visible: [id, name], masked: [email]}
    PEP3-->>UI: Filtered response

    U->>UI: Attempt to delete patient
    UI->>API: DELETE /patients/123
    API->>PEP2: Check authorization
    PEP2->>OPA: Query api.allow_request
    OPA-->>PEP2: {allowed: false, reason: "FRONT_DESK cannot DELETE"}
    PEP2-->>UI: 403 Forbidden
    UI-->>U: Access Denied
```

## Complexity Tracking

> No constitution violations requiring justification.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| N/A | - | - |

## Implementation Phases

### Phase 0: Research (COMPLETE)
- Technology decisions documented in research.md
- OPA policy architecture defined
- PEP locations identified

### Phase 1: Design & Contracts
- [ ] Define data-model.md for authorization entities
- [ ] Generate API contracts for policy endpoints
- [ ] Document OPA policy contracts in contracts/policies/
- [ ] Create quickstart.md for authorization testing

### Phase 2: Tasks Generation
- [ ] Run `/speckit.tasks` to generate implementation tasks

## Success Criteria

| Criteria | Measurement |
|----------|-------------|
| Unauthorized API calls blocked | 100% of role-violating requests return 403 |
| Sensitive fields masked | Fields hidden based on purpose |
| UI elements hidden | Buttons/links not shown for unauthorized actions |
| Audit trail complete | All policy decisions logged |
| Policy decision latency | <50ms p95 |
