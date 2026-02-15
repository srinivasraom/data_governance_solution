-- V11: Additional performance indexes

-- Composite indexes for common queries
CREATE INDEX idx_visits_patient_date ON visits(patient_id, visit_date DESC);
CREATE INDEX idx_audit_user_timestamp ON audit_logs(user_id, timestamp DESC);
CREATE INDEX idx_policy_log_user_timestamp ON policy_decision_logs(user_id, timestamp DESC);

-- Covering index for patient search results
CREATE INDEX idx_patients_search_cover ON patients(full_name, date_of_birth, phone, patient_id);

-- Index for active entities
CREATE INDEX idx_users_active_role ON users(active, role) WHERE active = TRUE;
CREATE INDEX idx_doctors_active_dept ON doctors(active, department_id) WHERE active = TRUE;
CREATE INDEX idx_departments_active_code ON departments(active, code) WHERE active = TRUE;
