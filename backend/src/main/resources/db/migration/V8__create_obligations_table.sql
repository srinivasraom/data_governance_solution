-- V8: Create obligations table
-- Dataset: DS-008 (GOVERNANCE, MEDIUM sensitivity)

CREATE TABLE obligations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    obligation_id VARCHAR(20) NOT NULL,
    user_id UUID REFERENCES users(id),
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    action_required TEXT NOT NULL,
    justification TEXT,
    satisfied BOOLEAN NOT NULL DEFAULT FALSE,
    satisfied_at TIMESTAMP,
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_obligation_id CHECK (obligation_id IN ('OBL-001', 'OBL-002', 'OBL-003', 'OBL-004', 'OBL-005'))
);

-- Indexes for obligation tracking
CREATE INDEX idx_obligations_user ON obligations(user_id);
CREATE INDEX idx_obligations_entity ON obligations(entity_type, entity_id);
CREATE INDEX idx_obligations_satisfied ON obligations(satisfied);
CREATE INDEX idx_obligations_expires ON obligations(expires_at) WHERE expires_at IS NOT NULL;
CREATE INDEX idx_obligations_created ON obligations(created_at);

-- Index for unsatisfied obligations
CREATE INDEX idx_obligations_pending ON obligations(user_id, created_at) WHERE satisfied = FALSE;
