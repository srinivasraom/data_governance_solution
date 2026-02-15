# Authorization Policy Contracts

**Feature**: 001-patient-registration
**Date**: 2026-02-07

This document defines the authorization contracts enforced by OPA policies.

## Policy Packages

| Package | File | Purpose |
|---------|------|---------|
| `api` | authz.rego | API request authorization |
| `rbac` | rbac.rego | Role-based access control |
| `catalog` | catalog.rego | Dataset access control |
| `field` | field_governance.rego | Field-level filtering |
| `purpose` | purpose_access.rego | Purpose-based access |
| `obligations` | obligations.rego | Obligation enforcement |

---

## Contract 1: API Authorization (api.allow_request)

**Package**: `api`
**Query**: `data.api.allow_request`

### Input Schema

```json
{
  "user": {
    "id": "string (UUID)",
    "username": "string",
    "role": "FRONT_DESK | NURSE | DOCTOR | ADMIN",
    "authenticated": "boolean"
  },
  "resource": "patients | visits | users | departments | doctors | compliance",
  "action": "CREATE | READ | UPDATE | DELETE"
}
```

### Output Schema

```json
{
  "result": true | false
}
```

### Decision Rules

| Role | Resource | Allowed Actions |
|------|----------|-----------------|
| ADMIN | * | CREATE, READ, UPDATE, DELETE |
| FRONT_DESK | patients | CREATE, READ, UPDATE |
| FRONT_DESK | visits | CREATE, READ |
| FRONT_DESK | departments | READ |
| FRONT_DESK | doctors | READ |
| NURSE | patients | READ |
| NURSE | visits | READ, UPDATE |
| DOCTOR | patients | READ |
| DOCTOR | visits | READ, UPDATE |

---

## Contract 2: Dataset Access (catalog.allow_dataset_access)

**Package**: `catalog`
**Query**: `data.catalog.allow_dataset_access`

### Input Schema

```json
{
  "user": {
    "id": "string",
    "role": "string",
    "authenticated": "boolean"
  },
  "dataset_id": "DS-001 | DS-002 | DS-003 | DS-004 | DS-005 | DS-006",
  "purpose": "REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY",
  "action": "CREATE | READ | UPDATE | DELETE"
}
```

### Dataset Catalog

| ID | Name | Classification | Allowed Purposes |
|----|------|----------------|------------------|
| DS-001 | patients | PHI | REGISTRATION, TREATMENT, BILLING, EMERGENCY |
| DS-002 | visits | PHI | REGISTRATION, TREATMENT, EMERGENCY |
| DS-003 | users | INTERNAL | AUDIT |
| DS-004 | departments | REFERENCE | REGISTRATION, TREATMENT, BILLING |
| DS-005 | doctors | REFERENCE | REGISTRATION, TREATMENT |
| DS-006 | audit_logs | INTERNAL | AUDIT |

---

## Contract 3: Field Visibility (field.visible_fields)

**Package**: `field`
**Query**: `data.field.visible_fields`

### Input Schema

```json
{
  "user": {
    "role": "string",
    "authenticated": "boolean"
  },
  "purpose": "REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY",
  "dataset_id": "string"
}
```

### Output Schema

```json
{
  "result": ["field1", "field2", "..."]
}
```

### Field Visibility Matrix (DS-001: patients)

| Field | REGISTRATION | TREATMENT | BILLING | EMERGENCY |
|-------|--------------|-----------|---------|-----------|
| id | VISIBLE | VISIBLE | VISIBLE | VISIBLE |
| patient_id | VISIBLE | VISIBLE | VISIBLE | VISIBLE |
| full_name | VISIBLE | VISIBLE | MASKED | VISIBLE |
| date_of_birth | VISIBLE | VISIBLE | MASKED | VISIBLE |
| gender | VISIBLE | VISIBLE | MASKED | VISIBLE |
| phone | VISIBLE | VISIBLE | MASKED | VISIBLE |
| email | VISIBLE | MASKED | VISIBLE | VISIBLE |
| address | VISIBLE | MASKED | VISIBLE | VISIBLE |

---

## Contract 4: Purpose Validation (purpose.allow_with_purpose)

**Package**: `purpose`
**Query**: `data.purpose.allow_with_purpose`

### Input Schema

```json
{
  "user": {
    "role": "string",
    "authenticated": "boolean"
  },
  "purpose": "REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY",
  "action": "CREATE | READ | UPDATE | DELETE"
}
```

### Role-Purpose Matrix

| Role | REGISTRATION | TREATMENT | BILLING | AUDIT | EMERGENCY |
|------|--------------|-----------|---------|-------|-----------|
| FRONT_DESK | YES | NO | NO | NO | YES |
| NURSE | NO | YES | NO | NO | YES |
| DOCTOR | NO | YES | NO | NO | YES |
| ADMIN | YES | YES | YES | YES | YES |

### Purpose-Action Matrix

| Purpose | CREATE | READ | UPDATE | DELETE |
|---------|--------|------|--------|--------|
| REGISTRATION | YES | YES | YES | NO |
| TREATMENT | NO | YES | YES | NO |
| BILLING | NO | YES | NO | NO |
| AUDIT | NO | YES | NO | NO |
| EMERGENCY | YES | YES | YES | YES |

---

## Contract 5: Obligation Enforcement (obligations.enforcement_response)

**Package**: `obligations`
**Query**: `data.obligations.enforcement_response`

### Input Schema

```json
{
  "user": {
    "id": "string",
    "role": "string"
  },
  "purpose": "string",
  "justification": "string (required for EMERGENCY)",
  "dataset_classification": "PHI | PII | INTERNAL | REFERENCE",
  "action": "string",
  "audit_log_enabled": "boolean"
}
```

### Obligation Definitions

| ID | Trigger | Requirement | Auto-Satisfy |
|----|---------|-------------|--------------|
| OBL-001 | purpose == "EMERGENCY" | justification.length >= 10 | NO |
| OBL-002 | dataset_classification == "PHI" | audit_log_enabled == true | YES |
| OBL-003 | action == "EXPORT" | compliance_notified == true | NO |

### Output Schema

```json
{
  "result": {
    "required_obligations": ["OBL-001"],
    "unsatisfied_obligations": ["OBL-001"],
    "all_satisfied": false,
    "actions_required": [
      {
        "obligation": "OBL-001",
        "action": "Provide justification reason for emergency access",
        "field": "justification"
      }
    ],
    "proceed_allowed": false
  }
}
```

---

## HTTP Response Codes

| Scenario | HTTP Status | Error Code |
|----------|-------------|------------|
| Not authenticated | 401 | UNAUTHORIZED |
| Role lacks permission | 403 | AUTHORIZATION_ERROR |
| Obligation not satisfied | 428 | OBLIGATION_NOT_SATISFIED |
| Invalid purpose | 400 | INVALID_PURPOSE |
| Success | 200/201 | - |

---

## Request Headers

| Header | Required | Description |
|--------|----------|-------------|
| Authorization | Yes | Bearer JWT token |
| X-Access-Purpose | No | REGISTRATION, TREATMENT, BILLING, AUDIT, EMERGENCY |
| X-Emergency-Justification | Conditional | Required when purpose is EMERGENCY |

---

## Testing

### Test 1: FRONT_DESK can CREATE patients

```bash
curl -X POST http://localhost:8181/v1/data/api/allow_request \
  -H "Content-Type: application/json" \
  -d '{
    "input": {
      "user": {"id": "U001", "role": "FRONT_DESK", "authenticated": true},
      "resource": "patients",
      "action": "CREATE"
    }
  }'
# Expected: {"result": true}
```

### Test 2: FRONT_DESK cannot DELETE patients

```bash
curl -X POST http://localhost:8181/v1/data/api/allow_request \
  -H "Content-Type: application/json" \
  -d '{
    "input": {
      "user": {"id": "U001", "role": "FRONT_DESK", "authenticated": true},
      "resource": "patients",
      "action": "DELETE"
    }
  }'
# Expected: {"result": false}
```

### Test 3: Emergency access requires justification

```bash
curl -X POST http://localhost:8181/v1/data/obligations/enforcement_response \
  -H "Content-Type: application/json" \
  -d '{
    "input": {
      "user": {"id": "U001", "role": "NURSE"},
      "purpose": "EMERGENCY",
      "justification": ""
    }
  }'
# Expected: {"result": {"all_satisfied": false, "unsatisfied_obligations": ["OBL-001"]}}
```
