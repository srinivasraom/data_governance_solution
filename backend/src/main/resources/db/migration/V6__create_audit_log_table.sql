-- V6: Create audit_logs table
-- Dataset: DS-006 (AUDIT, HIGH sensitivity)

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    old_values JSONB,
    new_values JSONB,
    purpose VARCHAR(50) NOT NULL,
    policy_decision JSONB NOT NULL DEFAULT '{}',
    ip_address VARCHAR(45),
    user_agent TEXT,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_action CHECK (action IN ('CREATE', 'READ', 'UPDATE', 'DELETE', 'SEARCH', 'EXPORT')),
    CONSTRAINT chk_entity_type CHECK (entity_type IN ('PATIENT', 'VISIT', 'USER', 'DEPARTMENT', 'DOCTOR'))
);

-- Indexes for audit queries
CREATE INDEX idx_audit_user ON audit_logs(user_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_purpose ON audit_logs(purpose);
CREATE INDEX idx_audit_timestamp ON audit_logs(timestamp);

-- Partitioning preparation: index on timestamp for efficient range queries
CREATE INDEX idx_audit_timestamp_entity ON audit_logs(timestamp, entity_type);
