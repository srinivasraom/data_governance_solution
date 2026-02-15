# Data Model: Hospital Patient Registration System

**Feature**: 001-patient-registration
**Date**: 2026-02-07
**Database**: PostgreSQL 15+
**Governance**: OPA Rego Policies with Data Catalog

## Entity Relationship Diagram

```text
┌─────────────────────────────────────────────────────────────────────────────┐
│                         DATA GOVERNANCE ENTITIES                             │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐          │
│  │  DataCatalog    │    │  DatasetEntry   │    │  FieldMetadata  │          │
│  ├─────────────────┤    ├─────────────────┤    ├─────────────────┤          │
│  │ id (PK)         │───<│ id (PK)         │───<│ id (PK)         │          │
│  │ name            │    │ catalog_id (FK) │    │ dataset_id (FK) │          │
│  │ description     │    │ dataset_id      │    │ field_name      │          │
│  │ owner           │    │ table_name      │    │ sensitivity     │          │
│  │ created_at      │    │ classification  │    │ is_pii          │          │
│  └─────────────────┘    │ sensitivity     │    │ mask_pattern    │          │
│                         │ retention_years │    │ purposes        │          │
│                         └─────────────────┘    └─────────────────┘          │
│                                                                              │
│  ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐          │
│  │  AccessPolicy   │    │  PolicyBinding  │    │  AccessPurpose  │          │
│  ├─────────────────┤    ├─────────────────┤    ├─────────────────┤          │
│  │ id (PK)         │───<│ id (PK)         │    │ id (PK)         │          │
│  │ name            │    │ policy_id (FK)  │    │ code            │          │
│  │ rego_path       │    │ dataset_id (FK) │    │ name            │          │
│  │ policy_type     │    │ role            │    │ description     │          │
│  │ active          │    │ purpose         │    │ allowed_actions │          │
│  └─────────────────┘    └─────────────────┘    └─────────────────┘          │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────┐
│                           CORE DOMAIN ENTITIES                               │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌─────────────────┐       ┌─────────────────┐       ┌─────────────────┐    │
│  │      User       │       │    Department   │       │     Doctor      │    │
│  ├─────────────────┤       ├─────────────────┤       ├─────────────────┤    │
│  │ id (PK)         │       │ id (PK)         │       │ id (PK)         │    │
│  │ username        │       │ name            │       │ name            │    │
│  │ password_hash   │       │ code            │       │ department_id   │    │
│  │ full_name       │       │ active          │       │ active          │    │
│  │ role            │       └─────────────────┘       └────────┬────────┘    │
│  │ department_id   │                                          │             │
│  │ active          │                                          │             │
│  └─────────────────┘                                          │             │
│                                                                │             │
│  ┌─────────────────┐       ┌─────────────────┐                │             │
│  │    Patient      │       │     Visit       │                │             │
│  ├─────────────────┤       ├─────────────────┤                │             │
│  │ id (PK)         │──────<│ id (PK)         │                │             │
│  │ patient_id      │       │ patient_id (FK) │>───────────────┘             │
│  │ full_name  [PII]│       │ visit_date      │                              │
│  │ dob        [PII]│       │ department_id   │                              │
│  │ phone      [PII]│       │ doctor_id       │                              │
│  │ email      [PII]│       │ notes           │                              │
│  │ address    [PII]│       │ purpose         │                              │
│  └─────────────────┘       │ created_by      │                              │
│                            └─────────────────┘                              │
│                                                                              │
│  ┌─────────────────┐       ┌─────────────────┐                              │
│  │   AuditLog      │       │ PolicyDecisionLog│                             │
│  ├─────────────────┤       ├─────────────────┤                              │
│  │ id (PK)         │       │ id (PK)         │                              │
│  │ user_id         │       │ user_id         │                              │
│  │ action          │       │ policy_query    │                              │
│  │ entity_type     │       │ input_hash      │                              │
│  │ entity_id       │       │ decision        │                              │
│  │ old_values      │       │ reason          │                              │
│  │ new_values      │       │ dataset_id      │                              │
│  │ purpose         │       │ timestamp       │                              │
│  │ policy_decision │       │ latency_ms      │                              │
│  └─────────────────┘       └─────────────────┘                              │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Data Governance Entities

### DataCatalog

Top-level catalog container for organizing datasets.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Catalog ID |
| name | VARCHAR(100) | UNIQUE, NOT NULL | Catalog name |
| description | TEXT | NULL | Catalog description |
| owner | VARCHAR(100) | NOT NULL | Responsible team/person |
| created_at | TIMESTAMP | NOT NULL | Creation time |
| updated_at | TIMESTAMP | NOT NULL | Last update |

### DatasetEntry

Represents a database table as a governed dataset.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Dataset ID (e.g., DS-001) |
| catalog_id | UUID | FK → DataCatalog.id | Parent catalog |
| dataset_id | VARCHAR(20) | UNIQUE, NOT NULL | Human-readable ID |
| table_name | VARCHAR(100) | NOT NULL | Physical table name |
| classification | VARCHAR(50) | NOT NULL | PHI, PII, INTERNAL, REFERENCE |
| sensitivity | VARCHAR(20) | NOT NULL | HIGH, MEDIUM, LOW |
| retention_years | INTEGER | NOT NULL | Data retention period |
| allowed_purposes | JSONB | NOT NULL | Array of allowed purpose codes |
| created_at | TIMESTAMP | NOT NULL | Creation time |
| updated_at | TIMESTAMP | NOT NULL | Last update |

**Seed Data - Datasets**:

| dataset_id | table_name | classification | sensitivity |
|------------|------------|----------------|-------------|
| DS-001 | patients | PHI | HIGH |
| DS-002 | visits | PHI | HIGH |
| DS-003 | users | INTERNAL | MEDIUM |
| DS-004 | departments | REFERENCE | LOW |
| DS-005 | doctors | REFERENCE | LOW |
| DS-006 | audit_logs | AUDIT | HIGH |

### FieldMetadata

Field-level governance metadata for sensitive data handling.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Metadata ID |
| dataset_id | UUID | FK → DatasetEntry.id | Parent dataset |
| field_name | VARCHAR(100) | NOT NULL | Column name |
| sensitivity | VARCHAR(20) | NOT NULL | HIGH, MEDIUM, LOW |
| is_pii | BOOLEAN | NOT NULL | PII flag |
| mask_pattern | VARCHAR(50) | NULL | Masking pattern (e.g., "***") |
| allowed_purposes | JSONB | NOT NULL | Purposes that can view this field |
| encryption_required | BOOLEAN | DEFAULT FALSE | At-rest encryption |

**Seed Data - Patient Field Metadata**:

| field_name | sensitivity | is_pii | mask_pattern | allowed_purposes |
|------------|-------------|--------|--------------|------------------|
| id | LOW | false | null | ["*"] |
| patient_id | LOW | false | null | ["*"] |
| full_name | HIGH | true | "***" | ["REGISTRATION", "TREATMENT"] |
| date_of_birth | HIGH | true | "****-**-**" | ["REGISTRATION", "TREATMENT"] |
| phone | HIGH | true | "***-***-****" | ["REGISTRATION", "TREATMENT"] |
| email | MEDIUM | true | "***@***" | ["REGISTRATION", "BILLING"] |
| address | HIGH | true | "***" | ["REGISTRATION", "BILLING"] |

### AccessPolicy

Reference to OPA Rego policy files.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Policy ID |
| name | VARCHAR(100) | UNIQUE, NOT NULL | Policy name |
| description | TEXT | NULL | What the policy enforces |
| rego_path | VARCHAR(255) | NOT NULL | Path to .rego file |
| policy_type | VARCHAR(50) | NOT NULL | AUTHZ, CATALOG, FIELD, ROW |
| version | VARCHAR(20) | NOT NULL | Policy version |
| active | BOOLEAN | DEFAULT TRUE | Is policy active |
| created_at | TIMESTAMP | NOT NULL | Creation time |

**Seed Data - Policies**:

| name | rego_path | policy_type |
|------|-----------|-------------|
| authz | policies/authz.rego | AUTHZ |
| catalog_access | policies/catalog.rego | CATALOG |
| field_governance | policies/field_governance.rego | FIELD |
| row_level_security | policies/rbac.rego | ROW |
| purpose_access | policies/purpose_access.rego | AUTHZ |

### PolicyBinding

Binds policies to datasets with role/purpose context.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Binding ID |
| policy_id | UUID | FK → AccessPolicy.id | Policy to apply |
| dataset_id | UUID | FK → DatasetEntry.id | Target dataset |
| role | VARCHAR(50) | NULL | Role constraint (or null for all) |
| purpose | VARCHAR(50) | NULL | Purpose constraint |
| actions | JSONB | NOT NULL | Allowed actions ["READ", "CREATE", etc.] |
| active | BOOLEAN | DEFAULT TRUE | Is binding active |

### AccessPurpose

Defines valid purposes for data access.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Purpose ID |
| code | VARCHAR(50) | UNIQUE, NOT NULL | Purpose code |
| name | VARCHAR(100) | NOT NULL | Display name |
| description | TEXT | NULL | Purpose description |
| allowed_actions | JSONB | NOT NULL | Actions for this purpose |
| requires_logging | BOOLEAN | DEFAULT TRUE | Enhanced audit logging |
| max_records | INTEGER | NULL | Max records per query (rate limit) |

**Seed Data - Purposes**:

| code | name | allowed_actions |
|------|------|-----------------|
| REGISTRATION | Patient Registration | ["CREATE", "READ", "UPDATE"] |
| TREATMENT | Clinical Treatment | ["READ", "UPDATE"] |
| BILLING | Billing & Insurance | ["READ"] |
| AUDIT | Compliance Audit | ["READ"] |
| EMERGENCY | Emergency Override | ["CREATE", "READ", "UPDATE", "DELETE"] |

### PolicyDecisionLog

Audit trail for OPA policy decisions (append-only).

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | UUID | PK | Log ID |
| user_id | UUID | FK → User.id | User who triggered check |
| policy_query | VARCHAR(255) | NOT NULL | OPA query path |
| input_hash | VARCHAR(64) | NOT NULL | SHA-256 of input |
| decision | BOOLEAN | NOT NULL | Allow/deny |
| reason | TEXT | NULL | Denial reason if rejected |
| dataset_id | VARCHAR(20) | NULL | Dataset accessed |
| purpose | VARCHAR(50) | NULL | Declared purpose |
| timestamp | TIMESTAMP | NOT NULL | Decision time |
| latency_ms | INTEGER | NOT NULL | Decision latency |

---

## Core Domain Entities

### Patient

Primary entity representing a person receiving care. **Dataset: DS-001**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Internal database ID |
| patient_id | VARCHAR(50) | UNIQUE, NOT NULL | LOW | Human-readable ID (PAT-{UUID}) |
| full_name | VARCHAR(200) | NOT NULL | **HIGH/PII** | Patient's full legal name |
| date_of_birth | DATE | NOT NULL | **HIGH/PII** | Birth date |
| gender | VARCHAR(20) | NULL | MEDIUM | Gender |
| phone | VARCHAR(20) | NOT NULL | **HIGH/PII** | Contact phone |
| email | VARCHAR(255) | NULL | **MEDIUM/PII** | Email address |
| address | TEXT | NULL | **HIGH/PII** | Full address |
| emergency_name | VARCHAR(200) | NULL | **HIGH/PII** | Emergency contact |
| emergency_phone | VARCHAR(20) | NULL | **HIGH/PII** | Emergency phone |
| created_at | TIMESTAMP | NOT NULL | LOW | Record creation |
| updated_at | TIMESTAMP | NOT NULL | LOW | Last update |
| created_by | UUID | FK → User.id | LOW | Creating user |

### Visit

Patient visit record. **Dataset: DS-002**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Internal ID |
| patient_id | UUID | FK → Patient.id | LOW | Patient reference |
| visit_date | DATE | NOT NULL | LOW | Visit date |
| department_id | UUID | FK → Department.id | LOW | Department |
| doctor_id | UUID | FK → Doctor.id | LOW | Assigned doctor |
| notes | TEXT | NULL | **HIGH** | Clinical notes |
| purpose | VARCHAR(50) | NOT NULL | LOW | Access purpose used |
| created_at | TIMESTAMP | NOT NULL | LOW | Record creation |
| updated_at | TIMESTAMP | NOT NULL | LOW | Last update |
| created_by | UUID | FK → User.id | LOW | Recording user |

### User

Staff member with system access. **Dataset: DS-003**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Internal ID |
| username | VARCHAR(50) | UNIQUE, NOT NULL | LOW | Login username |
| password_hash | VARCHAR(255) | NOT NULL | **HIGH** | BCrypt hash |
| full_name | VARCHAR(200) | NOT NULL | MEDIUM | Staff name |
| role | VARCHAR(50) | NOT NULL | LOW | FRONT_DESK, NURSE, DOCTOR, ADMIN |
| department_id | UUID | FK → Department.id | LOW | Primary department |
| active | BOOLEAN | NOT NULL | LOW | Account status |
| created_at | TIMESTAMP | NOT NULL | LOW | Creation time |
| updated_at | TIMESTAMP | NOT NULL | LOW | Last update |
| last_login_at | TIMESTAMP | NULL | LOW | Last login |

### Department

Hospital department. **Dataset: DS-004**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Internal ID |
| name | VARCHAR(100) | NOT NULL | LOW | Department name |
| code | VARCHAR(20) | UNIQUE, NOT NULL | LOW | Short code |
| active | BOOLEAN | NOT NULL | LOW | Active status |

### Doctor

Medical professional. **Dataset: DS-005**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Internal ID |
| name | VARCHAR(200) | NOT NULL | LOW | Doctor name |
| department_id | UUID | FK → Department.id | LOW | Department |
| active | BOOLEAN | NOT NULL | LOW | Active status |

### AuditLog (Enhanced)

Comprehensive audit with policy context. **Dataset: DS-006**

| Field | Type | Constraints | Sensitivity | Description |
|-------|------|-------------|-------------|-------------|
| id | UUID | PK | LOW | Log ID |
| user_id | UUID | FK → User.id | LOW | Acting user |
| action | VARCHAR(50) | NOT NULL | LOW | CREATE, READ, UPDATE, DELETE |
| entity_type | VARCHAR(50) | NOT NULL | LOW | PATIENT, VISIT, etc. |
| entity_id | UUID | NOT NULL | LOW | Affected entity |
| old_values | JSONB | NULL | **HIGH** | Previous values |
| new_values | JSONB | NULL | **HIGH** | New values |
| purpose | VARCHAR(50) | NOT NULL | LOW | Access purpose |
| policy_decision | JSONB | NOT NULL | LOW | OPA decision details |
| ip_address | VARCHAR(45) | NULL | LOW | Client IP |
| timestamp | TIMESTAMP | NOT NULL | LOW | Action time |

---

## Access Control Matrix (Dataset Level)

| Role | DS-001 Patients | DS-002 Visits | DS-003 Users | DS-004 Depts | DS-005 Doctors | DS-006 Audit |
|------|-----------------|---------------|--------------|--------------|----------------|--------------|
| FRONT_DESK | CRU | CR | R (self) | R | R | - |
| NURSE | R | RU | R (self) | R | R | - |
| DOCTOR | R | RU | R (self) | R | R | - |
| ADMIN | CRUD | CRUD | CRUD | CRUD | CRUD | R |

**Legend**: C=Create, R=Read, U=Update, D=Delete

---

## Database Migrations

```text
V1__create_users_table.sql
V2__create_departments_table.sql
V3__create_doctors_table.sql
V4__create_patients_table.sql
V5__create_visits_table.sql
V6__create_audit_log_table.sql
V7__create_data_catalog_tables.sql        # NEW: Governance entities
V8__create_policy_tables.sql              # NEW: Policy management
V9__create_policy_decision_log.sql        # NEW: Policy audit
V10__add_trigram_extension.sql
V11__create_indexes.sql
V12__seed_reference_data.sql
V13__seed_catalog_data.sql                # NEW: Dataset catalog
V14__seed_policy_bindings.sql             # NEW: Policy bindings
```

---

## OPA Data Sync

The data catalog is exported to OPA as JSON for policy decisions:

```json
{
  "catalog": {
    "datasets": {
      "DS-001": {
        "table": "patients",
        "classification": "PHI",
        "sensitivity": "HIGH",
        "fields": {
          "full_name": {"sensitivity": "HIGH", "pii": true},
          "date_of_birth": {"sensitivity": "HIGH", "pii": true}
        },
        "allowed_purposes": ["REGISTRATION", "TREATMENT", "BILLING"]
      }
    }
  },
  "roles": {
    "FRONT_DESK": {
      "datasets": ["DS-001", "DS-002", "DS-004", "DS-005"],
      "actions": ["CREATE", "READ", "UPDATE"]
    },
    "ADMIN": {
      "datasets": ["*"],
      "actions": ["*"]
    }
  },
  "purposes": {
    "REGISTRATION": {
      "allowed_actions": ["CREATE", "READ", "UPDATE"],
      "visible_fields": ["*"]
    },
    "BILLING": {
      "allowed_actions": ["READ"],
      "visible_fields": ["patient_id", "full_name", "address"]
    }
  }
}
```
