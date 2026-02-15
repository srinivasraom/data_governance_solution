# Tasks: Hospital Patient Registration System

**Input**: Design documents from `/specs/001-patient-registration/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Backend**: `backend/src/main/java/com/hospital/registration/`
- **Frontend**: `frontend/src/`
- **Migrations**: `backend/src/main/resources/db/migration/`
- **OPA Policies**: `opa/policies/`
- **Scripts**: Repository root (`start.sh`, `stop.sh`)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization, basic structure for both backend and frontend, and operational scripts

- [x] T001 Create backend project structure with Spring Boot 3.2+ and Java 21 in backend/
- [x] T002 [P] Create frontend project structure with React 18+ and Vite in frontend/
- [x] T003 [P] Create OPA policy bundle directory structure in opa/policies/
- [x] T004 Configure backend pom.xml with Spring Boot, Spring Security, Spring Data JPA, Flyway, PostgreSQL dependencies
- [x] T005 [P] Configure frontend package.json with React, TypeScript, React Router, Axios, React Hook Form, Zod, TanStack Query
- [x] T006 Configure backend application.yml with database, JWT, and OPA settings in backend/src/main/resources/application.yml
- [x] T007 [P] Configure frontend environment in frontend/.env.example and frontend/vite.config.ts
- [x] T008 Create Docker Compose file for PostgreSQL and OPA services in docker-compose.yml
- [x] T009 [P] Configure ESLint and Prettier for frontend in frontend/.eslintrc.js and frontend/.prettierrc
- [x] T010 [P] Configure Spotless for backend code formatting in backend/pom.xml
- [x] T011 [P] Create start.sh operational script for unified system startup in ./start.sh
- [x] T012 [P] Create stop.sh operational script for unified system shutdown in ./stop.sh
- [x] T013 [P] Create scripts/wait-for-it.sh utility for service readiness checks in ./scripts/wait-for-it.sh

**Checkpoint**: Project scaffolding complete - can run empty backend and frontend with operational scripts

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented. Includes authentication (US5) since it blocks all other stories.

**CRITICAL**: No user story work can begin until this phase is complete

### Database Schema & Migrations

- [x] T014 Create V1__create_users_table.sql migration in backend/src/main/resources/db/migration/
- [x] T015 [P] Create V2__create_departments_table.sql migration in backend/src/main/resources/db/migration/
- [x] T016 [P] Create V3__create_doctors_table.sql migration in backend/src/main/resources/db/migration/
- [x] T017 Create V4__create_patients_table.sql migration in backend/src/main/resources/db/migration/
- [x] T018 Create V5__create_visits_table.sql migration in backend/src/main/resources/db/migration/
- [x] T019 Create V6__create_audit_log_table.sql migration in backend/src/main/resources/db/migration/
- [x] T020 Create V7__create_policy_decision_log.sql migration for DS-007 dataset in backend/src/main/resources/db/migration/
- [x] T021 Create V8__create_obligations_table.sql migration for DS-008 dataset in backend/src/main/resources/db/migration/
- [x] T022 [P] Create V10__add_trigram_extension.sql for PostgreSQL text search in backend/src/main/resources/db/migration/
- [x] T023 [P] Create V11__create_indexes.sql for performance indexes in backend/src/main/resources/db/migration/
- [x] T024 Create V12__seed_reference_data.sql with departments and doctors seed data in backend/src/main/resources/db/migration/

### Base JPA Entities

- [x] T025 Create User entity with role enum in backend/src/main/java/com/hospital/registration/model/User.java
- [x] T026 [P] Create Department entity in backend/src/main/java/com/hospital/registration/model/Department.java
- [x] T027 [P] Create Doctor entity in backend/src/main/java/com/hospital/registration/model/Doctor.java
- [x] T028 Create AuditLog entity in backend/src/main/java/com/hospital/registration/model/AuditLog.java
- [x] T029 Create PolicyDecisionLog entity for DS-007 in backend/src/main/java/com/hospital/registration/model/PolicyDecisionLog.java
- [x] T030 Create Obligation entity for DS-008 in backend/src/main/java/com/hospital/registration/model/Obligation.java

### Authentication Infrastructure (User Story 5)

- [x] T031 Create UserRepository interface in backend/src/main/java/com/hospital/registration/repository/UserRepository.java
- [x] T032 Create JwtTokenProvider for JWT generation/validation in backend/src/main/java/com/hospital/registration/security/JwtTokenProvider.java
- [x] T033 Create JwtAuthenticationFilter for request authentication in backend/src/main/java/com/hospital/registration/security/JwtAuthenticationFilter.java
- [x] T034 Create SecurityConfig with JWT and CORS configuration in backend/src/main/java/com/hospital/registration/config/SecurityConfig.java
- [x] T035 Create AuthService for login/logout logic in backend/src/main/java/com/hospital/registration/service/AuthService.java
- [x] T036 Create LoginRequest and LoginResponse DTOs in backend/src/main/java/com/hospital/registration/dto/
- [x] T037 Create AuthController with login, logout, me endpoints in backend/src/main/java/com/hospital/registration/controller/AuthController.java
- [x] T038 Create V20__seed_test_users.sql with default admin user in backend/src/main/resources/db/migration/

### OPA Policy Enforcement Infrastructure

- [x] T039 Create OpaConfig for OPA client configuration in backend/src/main/java/com/hospital/registration/config/OpaConfig.java
- [x] T040 Create PolicyService for OPA HTTP client in backend/src/main/java/com/hospital/registration/service/PolicyService.java
- [x] T041 Create PolicyEnforcementFilter (PEP-2) for API authorization in backend/src/main/java/com/hospital/registration/security/PolicyEnforcementFilter.java
- [x] T042 Create FieldFilteringAspect (PEP-3) for response filtering in backend/src/main/java/com/hospital/registration/security/FieldFilteringAspect.java
- [x] T043 [P] Copy authz.rego policy to opa/policies/authz.rego
- [x] T044 [P] Copy rbac.rego policy to opa/policies/rbac.rego
- [x] T045 [P] Copy catalog.rego policy to opa/policies/catalog.rego
- [x] T046 [P] Copy field_governance.rego policy to opa/policies/field_governance.rego
- [x] T047 [P] Copy purpose_access.rego policy to opa/policies/purpose_access.rego
- [x] T048 [P] Copy obligations.rego policy to opa/policies/obligations.rego

### Obligation Enforcement Infrastructure

- [x] T049 Create ObligationRepository in backend/src/main/java/com/hospital/registration/repository/ObligationRepository.java
- [x] T050 Create PolicyDecisionLogRepository in backend/src/main/java/com/hospital/registration/repository/PolicyDecisionLogRepository.java
- [x] T051 Create ObligationService for tracking obligation fulfillment in backend/src/main/java/com/hospital/registration/service/ObligationService.java
- [x] T052 Create ObligationEnforcer component for enforcing obligations at PEP in backend/src/main/java/com/hospital/registration/security/ObligationEnforcer.java

### Error Handling & Logging

- [x] T053 Create GlobalExceptionHandler in backend/src/main/java/com/hospital/registration/exception/GlobalExceptionHandler.java
- [x] T054 [P] Create custom exceptions (ResourceNotFoundException, ValidationException, PolicyViolationException, ObligationNotSatisfiedException) in backend/src/main/java/com/hospital/registration/exception/
- [x] T055 [P] Configure Logback with PII masking in backend/src/main/resources/logback-spring.xml

### Frontend Authentication Infrastructure

- [x] T056 Create TypeScript types for auth in frontend/src/types/auth.ts
- [x] T057 Create API client base configuration with Axios interceptors in frontend/src/services/api.ts
- [x] T058 Create AuthContext for authentication state in frontend/src/context/AuthContext.tsx
- [x] T059 Create PolicyContext for client-side policy state (PEP-1) in frontend/src/context/PolicyContext.tsx
- [x] T060 Create ProtectedRoute component in frontend/src/components/ProtectedRoute.tsx
- [x] T061 Create LoginPage component in frontend/src/pages/LoginPage.tsx
- [x] T062 Create App router with protected routes in frontend/src/App.tsx
- [x] T063 [P] Create useAuth hook in frontend/src/hooks/useAuth.ts
- [x] T064 [P] Create usePolicy hook for policy-aware UI in frontend/src/hooks/usePolicy.ts

**Checkpoint**: Foundation ready - authentication working, OPA policies loaded, obligation enforcement in place, can proceed to user stories

---

## Phase 3: User Story 1 - Register New Patient (Priority: P1) MVP

**Goal**: Allow front-desk staff to register new patients with auto-generated patient IDs

**Independent Test**: Create a new patient record and verify unique patient ID generation and data storage

### Backend Implementation for US1

- [ ] T065 [P] [US1] Create Patient entity with all fields in backend/src/main/java/com/hospital/registration/model/Patient.java
- [ ] T066 [US1] Create PatientRepository with custom ID generation in backend/src/main/java/com/hospital/registration/repository/PatientRepository.java
- [ ] T067 [US1] Create PatientCreateRequest DTO with validation in backend/src/main/java/com/hospital/registration/dto/PatientCreateRequest.java
- [ ] T068 [P] [US1] Create PatientResponse DTO in backend/src/main/java/com/hospital/registration/dto/PatientResponse.java
- [ ] T069 [US1] Create PatientService with create and duplicate detection logic in backend/src/main/java/com/hospital/registration/service/PatientService.java
- [ ] T070 [US1] Create PatientController with POST /patients endpoint in backend/src/main/java/com/hospital/registration/controller/PatientController.java
- [ ] T071 [US1] Add audit logging for patient creation in PatientService
- [ ] T072 [US1] Integrate obligation enforcement (OBL-002 PHI logging) for patient creation

### Frontend Implementation for US1

- [ ] T073 [P] [US1] Create Patient TypeScript types in frontend/src/types/patient.ts
- [ ] T074 [US1] Create patient API service functions in frontend/src/services/patientService.ts
- [ ] T075 [US1] Create PatientForm component with validation in frontend/src/components/PatientForm.tsx
- [ ] T076 [US1] Create PatientRegistrationPage with form and confirmation in frontend/src/pages/PatientRegistrationPage.tsx
- [ ] T077 [US1] Add patient registration route to App router
- [ ] T078 [US1] Create success notification component for patient ID display in frontend/src/components/SuccessNotification.tsx

**Checkpoint**: User Story 1 complete - can register patients with unique IDs

---

## Phase 4: User Story 2 - Search Existing Patients (Priority: P2)

**Goal**: Allow staff to search patients by ID, name, or phone number

**Independent Test**: Create test patients, search by different criteria, verify correct results

### Backend Implementation for US2

- [ ] T079 [US2] Add search methods to PatientRepository with trigram search in backend/src/main/java/com/hospital/registration/repository/PatientRepository.java
- [ ] T080 [US2] Add search logic to PatientService with pagination in backend/src/main/java/com/hospital/registration/service/PatientService.java
- [ ] T081 [US2] Add GET /patients endpoint with search query params to PatientController
- [ ] T082 [P] [US2] Create PatientSearchResponse DTO with pagination in backend/src/main/java/com/hospital/registration/dto/PatientSearchResponse.java
- [ ] T083 [US2] Add audit logging for patient search operations
- [ ] T084 [US2] Integrate field filtering (PEP-3) for search results based on purpose

### Frontend Implementation for US2

- [ ] T085 [US2] Create PatientSearchBar component in frontend/src/components/PatientSearchBar.tsx
- [ ] T086 [US2] Create PatientList component with table display in frontend/src/components/PatientList.tsx
- [ ] T087 [US2] Create PatientSearchPage with search and results in frontend/src/pages/PatientSearchPage.tsx
- [ ] T088 [US2] Add patient search route to App router
- [ ] T089 [US2] Create EmptyState component for no results with register link in frontend/src/components/EmptyState.tsx
- [ ] T090 [P] [US2] Create usePatientSearch hook with debouncing in frontend/src/hooks/usePatientSearch.ts

**Checkpoint**: User Story 2 complete - can search patients by various criteria

---

## Phase 5: User Story 3 - Update Patient Details (Priority: P3)

**Goal**: Allow staff to update existing patient information

**Independent Test**: Find a patient, modify information, verify changes persist

### Backend Implementation for US3

- [ ] T091 [US3] Create PatientUpdateRequest DTO with validation in backend/src/main/java/com/hospital/registration/dto/PatientUpdateRequest.java
- [ ] T092 [US3] Add update logic to PatientService with change tracking in backend/src/main/java/com/hospital/registration/service/PatientService.java
- [ ] T093 [US3] Add GET /patients/{id} and PUT /patients/{id} endpoints to PatientController
- [ ] T094 [US3] Add audit logging for patient updates with old/new values
- [ ] T095 [US3] Integrate obligation enforcement for patient updates (OBL-002 PHI logging)

### Frontend Implementation for US3

- [ ] T096 [US3] Create PatientDetailPage with view/edit modes in frontend/src/pages/PatientDetailPage.tsx
- [ ] T097 [US3] Create PatientEditForm component reusing PatientForm in frontend/src/components/PatientEditForm.tsx
- [ ] T098 [US3] Add patient detail and edit routes to App router
- [ ] T099 [US3] Add edit button and navigation from PatientList to PatientDetailPage
- [ ] T100 [P] [US3] Create usePatientDetail hook in frontend/src/hooks/usePatientDetail.ts

**Checkpoint**: User Story 3 complete - can update patient information

---

## Phase 6: User Story 4 - Record Patient Visit (Priority: P4)

**Goal**: Allow staff to record patient visits with department and doctor assignments

**Independent Test**: Select a patient, create visit with date/department/doctor, verify visit history

### Backend Implementation for US4

- [ ] T101 [P] [US4] Create Visit entity in backend/src/main/java/com/hospital/registration/model/Visit.java
- [ ] T102 [US4] Create VisitRepository in backend/src/main/java/com/hospital/registration/repository/VisitRepository.java
- [ ] T103 [P] [US4] Create DepartmentRepository in backend/src/main/java/com/hospital/registration/repository/DepartmentRepository.java
- [ ] T104 [P] [US4] Create DoctorRepository in backend/src/main/java/com/hospital/registration/repository/DoctorRepository.java
- [ ] T105 [US4] Create VisitCreateRequest DTO in backend/src/main/java/com/hospital/registration/dto/VisitCreateRequest.java
- [ ] T106 [P] [US4] Create VisitResponse DTO in backend/src/main/java/com/hospital/registration/dto/VisitResponse.java
- [ ] T107 [US4] Create VisitService with create and list logic in backend/src/main/java/com/hospital/registration/service/VisitService.java
- [ ] T108 [US4] Create VisitController with POST and GET endpoints in backend/src/main/java/com/hospital/registration/controller/VisitController.java
- [ ] T109 [US4] Create ReferenceDataController for departments and doctors in backend/src/main/java/com/hospital/registration/controller/ReferenceDataController.java
- [ ] T110 [US4] Add audit logging for visit creation
- [ ] T111 [US4] Implement emergency access handling (OBL-001) with justification requirement

### Frontend Implementation for US4

- [ ] T112 [P] [US4] Create Visit TypeScript types in frontend/src/types/visit.ts
- [ ] T113 [P] [US4] Create Department and Doctor types in frontend/src/types/reference.ts
- [ ] T114 [US4] Create visit and reference data API services in frontend/src/services/visitService.ts
- [ ] T115 [US4] Create VisitForm component with department/doctor dropdowns in frontend/src/components/VisitForm.tsx
- [ ] T116 [US4] Create VisitHistoryList component in frontend/src/components/VisitHistoryList.tsx
- [ ] T117 [US4] Add visit section to PatientDetailPage
- [ ] T118 [US4] Create AddVisitModal component in frontend/src/components/AddVisitModal.tsx
- [ ] T119 [US4] Create EmergencyJustificationModal for OBL-001 in frontend/src/components/EmergencyJustificationModal.tsx
- [ ] T120 [P] [US4] Create useReferenceData hook for departments/doctors in frontend/src/hooks/useReferenceData.ts

**Checkpoint**: User Story 4 complete - can record and view patient visits with emergency access justification

---

## Phase 7: Compliance & Reporting

**Purpose**: Compliance reporting endpoints and obligation tracking for regulatory requirements

### Compliance Reporting Backend

- [ ] T121 Create ComplianceReportService for generating compliance reports in backend/src/main/java/com/hospital/registration/service/ComplianceReportService.java
- [ ] T122 Create ComplianceController with reporting endpoints in backend/src/main/java/com/hospital/registration/controller/ComplianceController.java
- [ ] T123 Implement GET /api/compliance/access-report endpoint for daily PHI access audit
- [ ] T124 Implement GET /api/compliance/emergency-log endpoint for emergency access log
- [ ] T125 Implement GET /api/compliance/violations endpoint for policy violation report
- [ ] T126 Implement GET /api/compliance/user-activity endpoint for user activity summary
- [ ] T127 [P] Create compliance report DTOs (AccessReportResponse, EmergencyLogResponse, ViolationReportResponse, UserActivityResponse) in backend/src/main/java/com/hospital/registration/dto/compliance/

### Compliance Reporting Frontend (Admin Only)

- [ ] T128 [P] Create compliance report TypeScript types in frontend/src/types/compliance.ts
- [ ] T129 Create compliance API service in frontend/src/services/complianceService.ts
- [ ] T130 Create ComplianceDashboardPage (admin only) in frontend/src/pages/admin/ComplianceDashboardPage.tsx
- [ ] T131 Create AccessReportTable component in frontend/src/components/compliance/AccessReportTable.tsx
- [ ] T132 Create EmergencyAccessLogTable component in frontend/src/components/compliance/EmergencyAccessLogTable.tsx
- [ ] T133 Create ViolationsTable component in frontend/src/components/compliance/ViolationsTable.tsx
- [ ] T134 Add compliance routes for admin role in App router

**Checkpoint**: Compliance reporting complete - admin can view PHI access audits, emergency access logs, and policy violations

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

### UI Polish

- [ ] T135 [P] Create responsive navigation header in frontend/src/components/Header.tsx
- [ ] T136 [P] Create Dashboard page with quick actions in frontend/src/pages/DashboardPage.tsx
- [ ] T137 [P] Add loading spinners and skeleton states in frontend/src/components/LoadingSpinner.tsx
- [ ] T138 Create toast notification system in frontend/src/components/Toast.tsx
- [ ] T139 [P] Add form field validation feedback styling in frontend/src/styles/

### Session Management (OBL-004)

- [ ] T140 Implement 15-minute session timeout with warning in frontend/src/context/AuthContext.tsx
- [ ] T141 Add session refresh mechanism on user activity
- [ ] T142 Create SessionTimeoutModal component in frontend/src/components/SessionTimeoutModal.tsx
- [ ] T143 Implement cache clearing on session timeout (OBL-004 enforcement)

### Account Security (OBL-005)

- [ ] T144 Implement account lockout after 3 failed login attempts in AuthService
- [ ] T145 Create AccountLockedPage component in frontend/src/pages/AccountLockedPage.tsx
- [ ] T146 Add lockout tracking and duration (5 minutes) in User entity and repository

### Audit & Compliance Infrastructure

- [ ] T147 Create AuditLogService for querying logs (admin only) in backend/src/main/java/com/hospital/registration/service/AuditLogService.java
- [ ] T148 Create AuditLogController with GET endpoint in backend/src/main/java/com/hospital/registration/controller/AuditLogController.java
- [ ] T149 Create PolicyDecisionLogService for tracking OPA decisions in backend/src/main/java/com/hospital/registration/service/PolicyDecisionLogService.java

### Performance

- [ ] T150 Add caching configuration for reference data in backend/src/main/java/com/hospital/registration/config/CacheConfig.java
- [ ] T151 [P] Add React Query caching configuration in frontend/src/services/queryClient.ts

### Documentation & Validation

- [ ] T152 Run quickstart.md validation - verify all setup steps work including start.sh and stop.sh
- [ ] T153 [P] Generate TypeScript types from OpenAPI spec
- [ ] T154 Create API documentation with SpringDoc in backend/

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Phase 1 (Setup + Scripts)
    |
    v
Phase 2 (Foundational + US5 Auth + Obligation Infrastructure)  <-- BLOCKS ALL USER STORIES
    |
    +---> Phase 3 (US1: Register) --> MVP CHECKPOINT
    |         |
    |         v
    +---> Phase 4 (US2: Search) --> Requires US1 for test data
    |         |
    |         v
    +---> Phase 5 (US3: Update) --> Requires US1, US2
    |         |
    |         v
    +---> Phase 6 (US4: Visits) --> Requires US1
    |
    v
Phase 7 (Compliance & Reporting) <-- After user stories for data
    |
    v
Phase 8 (Polish) <-- After desired user stories complete
```

### User Story Dependencies

| Story | Depends On | Can Start After |
|-------|------------|-----------------|
| US1 (Register) | Foundational | Phase 2 complete |
| US2 (Search) | Foundational | Phase 2 complete (test data from US1 helpful) |
| US3 (Update) | US1, US2 | Phase 4 complete (needs patient to edit) |
| US4 (Visits) | US1 | Phase 3 complete (needs patient for visit) |
| US5 (Login) | - | Part of Foundational phase |

### Within Each User Story

1. Backend entities/repositories before services
2. Services before controllers
3. DTOs can be parallel with entities
4. Frontend types before services
5. Frontend services before components
6. Components before pages

### Parallel Opportunities

**Phase 1 (Setup)**:
```
T001 (backend) || T002 (frontend) || T003 (OPA)
T004 (backend deps) || T005 (frontend deps)
T006 (backend config) || T007 (frontend config)
T011 (start.sh) || T012 (stop.sh) || T013 (wait-for-it.sh)
```

**Phase 2 (Foundational)**:
```
T015 (departments) || T016 (doctors) - different tables
T025-T030 - base entities can be parallel
T043-T048 - OPA policy files are independent
T056-T064 - frontend auth components largely parallel
```

**User Story Phases**:
```
Backend DTOs || Backend entities
Frontend types || Frontend services (once types done)
```

---

## Parallel Example: Phase 2 Foundational

```bash
# Batch 1: Database migrations (sequential due to Flyway ordering)
# But can prepare all files, then run migrations once

# Batch 2: Base entities (parallel - different files)
Task: "Create User entity in backend/.../model/User.java"
Task: "Create Department entity in backend/.../model/Department.java"
Task: "Create Doctor entity in backend/.../model/Doctor.java"
Task: "Create Obligation entity in backend/.../model/Obligation.java"
Task: "Create PolicyDecisionLog entity in backend/.../model/PolicyDecisionLog.java"

# Batch 3: OPA policies (all parallel - independent files)
Task: "Copy authz.rego to opa/policies/"
Task: "Copy rbac.rego to opa/policies/"
Task: "Copy catalog.rego to opa/policies/"
Task: "Copy field_governance.rego to opa/policies/"
Task: "Copy purpose_access.rego to opa/policies/"
Task: "Copy obligations.rego to opa/policies/"

# Batch 4: Frontend auth (parallel after AuthContext)
Task: "Create LoginPage in frontend/src/pages/"
Task: "Create ProtectedRoute in frontend/src/components/"
Task: "Create useAuth hook in frontend/src/hooks/"
Task: "Create usePolicy hook in frontend/src/hooks/"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (including operational scripts)
2. Complete Phase 2: Foundational (includes US5 Auth + Obligation infrastructure)
3. Complete Phase 3: User Story 1 (Register)
4. **STOP and VALIDATE**: Test patient registration independently
5. Demo: Login + Register new patient + See patient ID + Verify audit log

### Incremental Delivery

| Milestone | Stories | Capability |
|-----------|---------|------------|
| MVP | US1 | Login + Register patients + Audit logging |
| v0.2 | US1 + US2 | + Search patients with field filtering |
| v0.3 | US1 + US2 + US3 | + Update patients with change tracking |
| v0.4 | All User Stories | + Record visits + Emergency access |
| v1.0 | All + Compliance | + Compliance reporting dashboard |

### Task Count Summary

| Phase | Task Count | Parallel Tasks |
|-------|------------|----------------|
| Phase 1: Setup | 13 | 9 |
| Phase 2: Foundational | 51 | 22 |
| Phase 3: US1 Register | 14 | 4 |
| Phase 4: US2 Search | 12 | 3 |
| Phase 5: US3 Update | 10 | 2 |
| Phase 6: US4 Visits | 20 | 7 |
| Phase 7: Compliance | 14 | 3 |
| Phase 8: Polish | 20 | 6 |
| **Total** | **154** | **56** |

---

## Obligation Enforcement Summary

| Obligation | Trigger | Implementation Task | Enforcement Point |
|------------|---------|---------------------|-------------------|
| OBL-001 | EMERGENCY purpose | T111, T119 | PEP-2 (API) |
| OBL-002 | PHI data accessed | T072, T095 | PEP-3 (Field) |
| OBL-003 | Patient data exported | T122 (Compliance) | Business Layer |
| OBL-004 | Session timeout | T140, T143 | Frontend |
| OBL-005 | Failed logins > 3 | T144, T146 | Auth Service |

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- US5 (Login) is in Foundational because it blocks all other stories
- OPA policies already exist in specs/contracts/policies/ - copy to runtime opa/policies/
- Operational scripts (start.sh, stop.sh) provide standardized entry/exit points
- Compliance reporting is in Phase 7 to ensure data exists for reports
- Obligation enforcement is integrated throughout relevant user story tasks
