# Research: Hospital Patient Registration System

**Feature**: 001-patient-registration
**Date**: 2026-02-07
**Status**: Complete (Updated with OPA Policy Enforcement)

## Technology Decisions

### Backend Framework: Spring Boot 3.2+

**Decision**: Use Spring Boot 3.2+ with Java 21 for the backend REST API.

**Rationale**:
- Mature ecosystem for enterprise healthcare applications
- Built-in support for security (Spring Security), data access (Spring Data JPA)
- Excellent PostgreSQL integration via Hibernate
- Native support for REST API development with validation
- Strong typing and compile-time safety for healthcare data handling

**Alternatives Considered**:
- Node.js/Express: Faster prototyping but less mature for enterprise healthcare
- .NET Core: Comparable but user specified Java/Spring Boot
- Quarkus: Newer, less community support for healthcare patterns

### Frontend Framework: React 18+ with Vite

**Decision**: Use React 18 with TypeScript, built with Vite for fast development.

**Rationale**:
- User specified ReactJS as the frontend technology
- TypeScript adds type safety for patient data handling
- Large ecosystem of healthcare-focused UI libraries
- Vite provides fast HMR and build times
- Component-based architecture suits form-heavy registration workflows

**Alternatives Considered**:
- Next.js: SSR not required for internal staff application
- Vue.js: User specified React
- Angular: Heavier framework, steeper learning curve

### Database: PostgreSQL 15+

**Decision**: Use PostgreSQL 15+ as the primary database.

**Rationale**:
- User specified PostgreSQL
- ACID compliance critical for patient data integrity
- Excellent support for JSON fields (flexible patient metadata)
- Row-level security features support data governance requirements
- Mature tooling for migrations (Flyway)

**Alternatives Considered**:
- MySQL: Less feature-rich for security policies
- MongoDB: User specified PostgreSQL; relational model suits structured patient data

### Authentication: JWT with Spring Security

**Decision**: Use JWT tokens for stateless authentication with Spring Security.

**Rationale**:
- Stateless authentication enables horizontal scaling
- Token expiration supports 15-minute session timeout requirement
- Spring Security provides comprehensive authorization framework
- JWT claims carry user attributes for OPA policy decisions

**Alternatives Considered**:
- Session-based: Harder to scale, sticky sessions required
- OAuth2/OIDC: Overkill for single-hospital internal system (can add later)

---

## OPA Rego Policy Engine (NEW)

### Policy Engine: Open Policy Agent (OPA)

**Decision**: Use Open Policy Agent with Rego policies for catalog-driven data governance.

**Rationale**:
- User requires fine-grained policy enforcement at all tiers
- OPA is the industry standard for policy-as-code
- Rego provides declarative, testable policy language
- Supports RBAC, ABAC, and purpose-based access patterns
- Decouples policy from application code
- Policies can be updated without redeploying the application

**Implementation Architecture**:

```text
┌────────────────────────────────────────────────────────────────┐
│                    OPA Deployment Options                       │
├────────────────────────────────────────────────────────────────┤
│ Option 1: Sidecar (CHOSEN)                                      │
│   - OPA runs as separate container/process                      │
│   - REST API: POST /v1/data/{policy}                           │
│   - Low latency (same host), easy to scale                     │
│                                                                 │
│ Option 2: Library (opa-java)                                    │
│   - Embedded in Spring Boot                                     │
│   - Lower latency but couples OPA version to app               │
│                                                                 │
│ Option 3: OPA Envoy Plugin                                      │
│   - Service mesh integration                                    │
│   - Overkill for this scale                                    │
└────────────────────────────────────────────────────────────────┘
```

**Alternatives Considered**:
- Spring Security only: Cannot handle field-level filtering or catalog awareness
- Apache Shiro: Less community support, no policy-as-code
- Casbin: Less mature than OPA for healthcare use cases
- Custom policy engine: High development/maintenance cost

### Data Catalog Architecture

**Decision**: Implement a data catalog that maps database tables to governed datasets.

**Rationale**:
- Tables must be treated as datasets with metadata
- Each dataset has classification (PHI, PII, INTERNAL, REFERENCE)
- Catalog enables dynamic policy decisions based on data sensitivity
- Supports regulatory compliance reporting

**Catalog Structure**:

```json
{
  "datasets": {
    "DS-001": {
      "name": "patients",
      "table": "patients",
      "classification": "PHI",
      "sensitivity": "HIGH",
      "fields": {
        "id": {"sensitivity": "LOW", "pii": false},
        "patient_id": {"sensitivity": "LOW", "pii": false},
        "full_name": {"sensitivity": "HIGH", "pii": true},
        "date_of_birth": {"sensitivity": "HIGH", "pii": true},
        "phone": {"sensitivity": "HIGH", "pii": true},
        "email": {"sensitivity": "MEDIUM", "pii": true},
        "address": {"sensitivity": "HIGH", "pii": true}
      },
      "allowed_purposes": ["REGISTRATION", "TREATMENT", "BILLING"],
      "retention_years": 7
    }
  }
}
```

### Policy Enforcement Points (PEPs)

**Decision**: Implement five PEPs across the application tiers.

| PEP | Location | Purpose | OPA Query |
|-----|----------|---------|-----------|
| PEP-1 | React Context | UI element visibility | `data.ui.allowed_components` |
| PEP-2 | Spring Filter | API request authorization | `data.api.allow_request` |
| PEP-3 | AOP Aspect | Field-level response filtering | `data.field.filter_response` |
| PEP-4 | JPA Listener | Row-level query filtering | `data.row.allowed_records` |
| PEP-5 | PostgreSQL | Database RLS policies | SQL predicates from Rego |

**Implementation Details**:

**PEP-1 (Frontend)**:
```typescript
// PolicyContext.tsx
const useAllowedComponents = (role: string) => {
  const { data } = useQuery(['policy', 'ui', role],
    () => opaClient.query('data.ui.allowed_components', { role })
  );
  return data?.result || [];
};
```

**PEP-2 (Controller)**:
```java
// PolicyEnforcementFilter.java
@Component
public class PolicyEnforcementFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(request, response, chain) {
        PolicyInput input = buildInput(request);
        PolicyDecision decision = opaClient.evaluate("data.api.allow_request", input);
        if (!decision.isAllowed()) {
            throw new AccessDeniedException(decision.getReason());
        }
        chain.doFilter(request, response);
    }
}
```

**PEP-3 (Business Layer)**:
```java
// FieldFilteringAspect.java
@Aspect
@Component
public class FieldFilteringAspect {
    @AfterReturning(pointcut = "@annotation(FilterFields)", returning = "result")
    public Object filterFields(JoinPoint jp, Object result) {
        PolicyInput input = buildInput(SecurityContext.getUser(), result);
        FieldMask mask = opaClient.evaluate("data.field.filter_response", input);
        return applyMask(result, mask);
    }
}
```

### RBAC + ABAC Hybrid Model

**Decision**: Combine Role-Based and Attribute-Based Access Control.

**RBAC Roles**:
| Role | Description | Base Permissions |
|------|-------------|------------------|
| FRONT_DESK | Registration staff | Create/Read/Update patients, Create visits |
| NURSE | Clinical staff | Read patients, Read/Update visits |
| DOCTOR | Physicians | Read patients, Read/Update visits, View notes |
| ADMIN | System administrators | Full access + user management |

**ABAC Attributes**:
| Attribute | Source | Use |
|-----------|--------|-----|
| user.role | JWT claim | Role-based rules |
| user.department | JWT claim | Department-scoped access |
| user.purpose | Request header | Purpose-based access |
| resource.sensitivity | Catalog | Field filtering |
| resource.classification | Catalog | Dataset access |
| time.current | System | Time-based restrictions |

### Purpose-Based Access Control

**Decision**: Require explicit purpose for accessing sensitive data.

**Allowed Purposes**:
| Purpose | Description | Allowed Actions |
|---------|-------------|-----------------|
| REGISTRATION | Patient registration flow | Create/Update patient, Create visit |
| TREATMENT | Clinical care delivery | Read patient, Update visit notes |
| BILLING | Billing and insurance | Read patient demographics |
| AUDIT | Compliance review | Read-only audit logs |
| EMERGENCY | Emergency override | Full access with enhanced logging |

**Enforcement**:
```rego
# purpose_access.rego
allow_data_access {
    input.purpose in data.catalog.datasets[input.dataset].allowed_purposes
    has_role_for_purpose(input.user.role, input.purpose)
}
```

---

## Patient ID Generation

**Decision**: Use UUID v4 with hospital prefix for patient IDs.

**Rationale**:
- Globally unique without central coordination
- Format: `PAT-{UUID}` (e.g., `PAT-a1b2c3d4-e5f6-7890-abcd-ef1234567890`)
- Prefix enables visual identification as patient record
- No sequential IDs that could leak patient count information

**Alternatives Considered**:
- Sequential IDs: Security concern (predictable)
- Custom algorithm: Unnecessary complexity

## API Design: RESTful with OpenAPI 3.0

**Decision**: RESTful API design documented with OpenAPI 3.0 specification.

**Rationale**:
- Constitution requires documented API contracts before implementation
- OpenAPI enables code generation for frontend TypeScript types
- Standard REST patterns for CRUD operations on patients and visits
- Consistent error response structure per constitution

**Error Response Format** (with policy violation details):

```json
{
  "error": {
    "code": "POLICY_VIOLATION",
    "message": "Access denied by data governance policy",
    "details": {
      "policy": "data.api.allow_request",
      "reason": "User role FRONT_DESK cannot access dataset audit_logs",
      "dataset": "DS-006",
      "required_roles": ["ADMIN"]
    },
    "timestamp": "2026-02-07T10:30:00Z",
    "traceId": "abc123"
  }
}
```

## Testing Strategy

**Decision**: Multi-layer testing including OPA policy tests.

**Backend Testing**:
- Unit tests: JUnit 5 + Mockito for service layer
- Contract tests: MockMvc for REST endpoint validation
- Integration tests: Testcontainers with PostgreSQL + OPA
- Policy tests: OPA test framework for Rego policies

**Frontend Testing**:
- Component tests: Jest + React Testing Library
- Integration tests: MSW for API mocking
- Policy tests: Mock OPA responses for UI permission tests

**OPA Policy Testing**:
```rego
# authz_test.rego
test_front_desk_can_create_patient {
    allow_request with input as {
        "user": {"role": "FRONT_DESK"},
        "method": "POST",
        "path": "/api/patients"
    }
}

test_front_desk_cannot_access_audit {
    not allow_request with input as {
        "user": {"role": "FRONT_DESK"},
        "method": "GET",
        "path": "/api/audit-logs"
    }
}
```

**Rationale**:
- Constitution requires contract tests and unit tests
- OPA policies are code and must be tested
- MockMvc validates API contracts match OpenAPI spec
- Testcontainers ensures database + OPA compatibility

## Security Considerations

### Sensitive Data Handling

**PII Fields** (require masking in logs, policy-controlled access):
- Full name
- Date of birth
- Phone number
- Email
- Address
- Emergency contact information

**Implementation**:
- Data catalog defines field sensitivity levels
- OPA policies determine field visibility per user/purpose
- Log masking via Logback pattern layout
- PostgreSQL pgcrypto for column-level encryption

### Audit Logging (Policy-Enhanced)

**Decision**: Implement comprehensive audit logging with policy decision context.

**Events to Log**:
- Patient record created/updated/viewed
- Visit record created/updated
- User login/logout
- Failed access attempts
- **Policy decisions** (allow/deny with reason)

**Log Format**: Structured JSON with policy context

```json
{
  "timestamp": "2026-02-07T10:30:00Z",
  "userId": "user123",
  "action": "PATIENT_VIEW",
  "patientId": "PAT-xxx",
  "sourceIp": "192.168.1.100",
  "result": "ALLOWED",
  "policy": {
    "query": "data.api.allow_request",
    "decision": true,
    "purpose": "REGISTRATION",
    "dataset": "DS-001"
  }
}
```

## Performance Considerations

### OPA Decision Latency

**Decision**: Target <50ms for policy decisions.

**Optimizations**:
- OPA sidecar deployment (same host, low network latency)
- Policy bundle preloading (no runtime compilation)
- Decision caching for repeated queries (with TTL)
- Partial evaluation for complex policies

**Benchmarks** (expected):
| Query Type | Target Latency |
|------------|----------------|
| Simple RBAC check | <5ms |
| Field filtering | <20ms |
| Row-level predicate | <30ms |
| Complex ABAC | <50ms |

### Search Optimization

**Decision**: Use PostgreSQL full-text search with trigram indexes.

**Rationale**:
- Supports partial name matching (requirement: search by name)
- GIN indexes for fast text search on name fields
- Trigram extension handles typos and partial matches

## Dependencies Summary

### Backend Dependencies

| Dependency | Version | Purpose |
|------------|---------|---------|
| Spring Boot | 3.2+ | Application framework |
| Spring Security | 6.x | Authentication/authorization |
| Spring Data JPA | 3.x | Data access layer |
| PostgreSQL Driver | 42.x | Database connectivity |
| Flyway | 10.x | Database migrations |
| Lombok | 1.18+ | Boilerplate reduction |
| MapStruct | 1.5+ | DTO mapping |
| SpringDoc OpenAPI | 2.x | API documentation |
| OkHttp | 4.x | OPA HTTP client |

### Frontend Dependencies

| Dependency | Version | Purpose |
|------------|---------|---------|
| React | 18+ | UI framework |
| TypeScript | 5.x | Type safety |
| Vite | 5.x | Build tool |
| React Router | 6.x | Client-side routing |
| Axios | 1.x | HTTP client |
| React Hook Form | 7.x | Form handling |
| Zod | 3.x | Validation |
| TanStack Query | 5.x | Server state management |

### OPA Dependencies

| Component | Version | Purpose |
|-----------|---------|---------|
| OPA Server | 0.60+ | Policy engine |
| Rego | - | Policy language |
| OPA Bundle | - | Policy packaging |
