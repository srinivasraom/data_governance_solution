# API Call Graph

This document visualizes the API call flows and their authorization requirements.

## Complete API Call Graph

```mermaid
flowchart TB
    subgraph Client["Client Layer"]
        FE["React Frontend"]
        PEP1["PEP-1: PolicyContext"]
    end

    subgraph Auth["Authentication Flow"]
        LOGIN["POST /auth/login"]
        LOGOUT["POST /auth/logout"]
        REFRESH["POST /auth/refresh"]
        ME["GET /auth/me"]
    end

    subgraph Patients["Patient Operations (DS-001)"]
        P_LIST["GET /patients"]
        P_CREATE["POST /patients"]
        P_GET["GET /patients/{id}"]
        P_UPDATE["PUT /patients/{id}"]
        P_DELETE["DELETE /patients/{id}"]
    end

    subgraph Visits["Visit Operations (DS-002)"]
        V_LIST["GET /patients/{id}/visits"]
        V_CREATE["POST /patients/{id}/visits"]
        V_GET["GET /visits/{id}"]
        V_UPDATE["PUT /visits/{id}"]
        V_DELETE["DELETE /visits/{id}"]
    end

    subgraph Reference["Reference Data"]
        DEPTS["GET /departments"]
        DOCS["GET /doctors"]
    end

    subgraph Audit["Audit & Compliance (DS-006)"]
        LOGS["GET /audit-logs"]
        REPORTS["GET /compliance/reports"]
    end

    subgraph Policy["Policy Endpoints"]
        PERMS["GET /policy/permissions"]
        CHECK["POST /policy/check"]
    end

    subgraph PEPs["Policy Enforcement"]
        PEP2["PEP-2: API AuthZ"]
        PEP3["PEP-3: Field Filter"]
        PEP4["PEP-4: Obligations"]
    end

    subgraph Backend["Backend Services"]
        OPA["OPA Engine"]
        DB["PostgreSQL"]
    end

    FE --> PEP1
    PEP1 --> |"Query UI visibility"| OPA

    FE --> LOGIN
    FE --> LOGOUT
    FE --> REFRESH
    FE --> ME

    FE --> P_LIST
    FE --> P_CREATE
    FE --> P_GET
    FE --> P_UPDATE
    FE --> P_DELETE

    FE --> V_LIST
    FE --> V_CREATE
    FE --> V_GET
    FE --> V_UPDATE
    FE --> V_DELETE

    FE --> DEPTS
    FE --> DOCS

    FE --> LOGS
    FE --> REPORTS

    FE --> PERMS
    FE --> CHECK

    P_LIST --> PEP2
    P_CREATE --> PEP2
    P_GET --> PEP2
    P_UPDATE --> PEP2
    P_DELETE --> PEP2

    V_LIST --> PEP2
    V_CREATE --> PEP2
    V_GET --> PEP2
    V_UPDATE --> PEP2
    V_DELETE --> PEP2

    LOGS --> PEP2
    REPORTS --> PEP2

    PEP2 --> |"Check authorization"| OPA
    PEP2 --> PEP4
    PEP4 --> |"Check obligations"| OPA
    PEP4 --> DB
    DB --> PEP3
    PEP3 --> |"Get field mask"| OPA
    PEP3 --> FE
```

## Authentication Flow

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant API as Backend API
    participant JWT as JWT Service
    participant DB as Database

    U->>FE: Enter credentials
    FE->>API: POST /auth/login
    API->>DB: Validate credentials
    DB-->>API: User record
    API->>JWT: Generate token
    JWT-->>API: JWT (15min expiry)
    API-->>FE: {token, expiresIn, user}
    FE->>FE: Store token, start refresh timer

    Note over FE,API: Subsequent requests include Authorization: Bearer {token}

    FE->>API: GET /auth/me
    API->>JWT: Validate token
    JWT-->>API: Token valid
    API-->>FE: {user, permissions}

    Note over FE,API: Before token expires...

    FE->>API: POST /auth/refresh
    API->>JWT: Generate new token
    JWT-->>API: New JWT
    API-->>FE: {token, expiresIn}
```

## Patient CRUD with PEP Flow

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant PEP2 as PEP-2 (AuthZ)
    participant PEP3 as PEP-3 (Fields)
    participant PEP4 as PEP-4 (Oblig)
    participant OPA as OPA Engine
    participant SVC as Service
    participant DB as Database

    Note over U,DB: CREATE Patient (FRONT_DESK, ADMIN only)
    U->>FE: Submit patient form
    FE->>PEP2: POST /patients<br/>X-Access-Purpose: REGISTRATION
    PEP2->>OPA: data.api.allow_request
    OPA-->>PEP2: {allowed: true}
    PEP2->>SVC: Create patient
    SVC->>DB: INSERT INTO patients
    DB-->>SVC: Patient record
    SVC-->>FE: 201 Created

    Note over U,DB: READ Patient (All roles, field-filtered)
    U->>FE: View patient
    FE->>PEP2: GET /patients/{id}<br/>X-Access-Purpose: BILLING
    PEP2->>OPA: data.api.allow_request
    OPA-->>PEP2: {allowed: true}
    PEP2->>SVC: Get patient
    SVC->>DB: SELECT * FROM patients
    DB-->>PEP3: Patient data
    PEP3->>OPA: data.field.visible_fields
    OPA-->>PEP3: {masked: [fullName, dateOfBirth]}
    PEP3-->>FE: Patient with masked fields

    Note over U,DB: DELETE Patient (ADMIN only)
    U->>FE: Delete patient
    FE->>PEP2: DELETE /patients/{id}<br/>X-Delete-Justification: ...
    PEP2->>OPA: data.api.allow_request
    alt Role is FRONT_DESK
        OPA-->>PEP2: {allowed: false}
        PEP2-->>FE: 403 Forbidden
    else Role is ADMIN
        OPA-->>PEP2: {allowed: true}
        PEP2->>PEP4: Check obligations
        PEP4->>OPA: data.obligations.check
        OPA-->>PEP4: {satisfied: true}
        PEP4->>SVC: Delete patient
        SVC->>DB: UPDATE patients SET deleted=true
        DB-->>SVC: OK
        SVC-->>FE: 204 No Content
    end
```

## Emergency Access Flow

```mermaid
sequenceDiagram
    participant U as User (NURSE)
    participant FE as Frontend
    participant PEP2 as PEP-2 (AuthZ)
    participant PEP4 as PEP-4 (Oblig)
    participant OPA as OPA Engine
    participant SVC as Service
    participant DB as Database
    participant AUDIT as Audit Log

    U->>FE: Emergency patient access
    FE->>PEP2: GET /patients/{id}<br/>X-Access-Purpose: EMERGENCY
    PEP2->>OPA: data.api.allow_request
    OPA-->>PEP2: {allowed: true, obligations: [OBL-001]}

    PEP2->>PEP4: Check obligations
    PEP4->>PEP4: Check X-Emergency-Justification header

    alt No justification provided
        PEP4-->>FE: 428 Precondition Required<br/>{unsatisfied: [OBL-001]}
        FE->>U: Prompt for justification
        U->>FE: Enter justification
        FE->>PEP2: GET /patients/{id}<br/>X-Emergency-Justification: "Patient cardiac arrest..."
        PEP2->>PEP4: Check obligations
        PEP4->>PEP4: Justification ≥ 10 chars ✓
    end

    PEP4->>AUDIT: Log emergency access
    PEP4->>SVC: Get patient (all fields)
    SVC->>DB: SELECT * FROM patients
    DB-->>SVC: Full patient data
    SVC-->>FE: 200 OK (no field masking)

    Note over AUDIT: Webhook sent to compliance team
```

## Role-Based Endpoint Access Matrix

```mermaid
graph LR
    subgraph Roles
        FD[FRONT_DESK]
        NU[NURSE]
        DO[DOCTOR]
        AD[ADMIN]
    end

    subgraph Endpoints
        subgraph "Patients"
            PC[POST /patients]
            PG[GET /patients]
            PU[PUT /patients]
            PD[DELETE /patients]
        end

        subgraph "Visits"
            VC[POST /visits]
            VG[GET /visits]
            VU[PUT /visits]
            VD[DELETE /visits]
        end

        subgraph "Audit"
            AL[GET /audit-logs]
            CR[GET /compliance/reports]
        end
    end

    FD -->|CREATE| PC
    FD -->|READ| PG
    FD -->|UPDATE| PU
    FD -->|CREATE| VC
    FD -->|READ| VG

    NU -->|READ| PG
    NU -->|READ| VG
    NU -->|UPDATE| VU

    DO -->|READ| PG
    DO -->|READ| VG
    DO -->|UPDATE| VU

    AD -->|CRUD| PC
    AD -->|CRUD| PG
    AD -->|CRUD| PU
    AD -->|CRUD| PD
    AD -->|CRUD| VC
    AD -->|CRUD| VG
    AD -->|CRUD| VU
    AD -->|CRUD| VD
    AD -->|READ| AL
    AD -->|READ| CR

    style PC fill:#90EE90
    style PG fill:#90EE90
    style PU fill:#90EE90
    style PD fill:#FF6B6B
    style VC fill:#90EE90
    style VG fill:#90EE90
    style VU fill:#90EE90
    style VD fill:#FF6B6B
    style AL fill:#FFD700
    style CR fill:#FFD700
```

## Purpose-Based Field Visibility

```mermaid
graph TB
    subgraph Purposes
        REG[REGISTRATION]
        TRT[TREATMENT]
        BIL[BILLING]
        EMR[EMERGENCY]
    end

    subgraph "Patient Fields"
        FN[fullName]
        DOB[dateOfBirth]
        PH[phone]
        EM[email]
        AD[address]
    end

    subgraph Visibility
        VIS[VISIBLE]
        MSK[MASKED]
    end

    REG --> |all fields| VIS
    TRT --> |clinical fields| VIS
    TRT --> |billing fields| MSK
    BIL --> |demographic fields| MSK
    BIL --> |billing fields| VIS
    EMR --> |all fields| VIS

    FN --> |HIGH sensitivity| DOB
    DOB --> |HIGH sensitivity| PH
    PH --> |HIGH sensitivity| EM
    EM --> |MEDIUM sensitivity| AD

    style VIS fill:#90EE90
    style MSK fill:#FF6B6B
    style EMR fill:#FFD700
```

## API Endpoint Summary

| Endpoint | Method | Roles | Purpose Required | PEPs Active |
|----------|--------|-------|------------------|-------------|
| `/auth/login` | POST | Public | - | - |
| `/auth/logout` | POST | All | - | PEP-1 |
| `/auth/refresh` | POST | All | - | PEP-1 |
| `/auth/me` | GET | All | - | PEP-1 |
| `/patients` | GET | All | Yes | PEP-2, PEP-3 |
| `/patients` | POST | FD, AD | Yes | PEP-2 |
| `/patients/{id}` | GET | All | Yes | PEP-2, PEP-3, PEP-4 |
| `/patients/{id}` | PUT | FD, AD | Yes | PEP-2 |
| `/patients/{id}` | DELETE | AD | Yes | PEP-2, PEP-4 |
| `/patients/{id}/visits` | GET | All | Yes | PEP-2 |
| `/patients/{id}/visits` | POST | FD, AD | Yes | PEP-2 |
| `/visits/{id}` | GET | All | Yes | PEP-2 |
| `/visits/{id}` | PUT | NU, DO, AD | Yes | PEP-2 |
| `/visits/{id}` | DELETE | AD | Yes | PEP-2 |
| `/departments` | GET | All | - | PEP-1 |
| `/doctors` | GET | All | - | PEP-1 |
| `/audit-logs` | GET | AD | Yes | PEP-2 |
| `/compliance/reports` | GET | AD | Yes | PEP-2 |
| `/policy/permissions` | GET | All | - | PEP-1 |
| `/policy/check` | POST | All | - | PEP-1 |

**Legend**: FD=FRONT_DESK, NU=NURSE, DO=DOCTOR, AD=ADMIN
