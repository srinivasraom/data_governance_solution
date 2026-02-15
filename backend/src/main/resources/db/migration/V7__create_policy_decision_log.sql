-- V7: Create policy_decision_logs table
-- Dataset: DS-007 (AUDIT, HIGH sensitivity)

CREATE TABLE policy_decision_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    policy_query VARCHAR(255) NOT NULL,
    input_hash VARCHAR(64) NOT NULL,
    decision BOOLEAN NOT NULL,
    reason TEXT,
    dataset_id VARCHAR(20),
    purpose VARCHAR(50),
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    latency_ms INTEGER NOT NULL DEFAULT 0
);

-- Indexes for policy decision analysis
CREATE INDEX idx_policy_log_user ON policy_decision_logs(user_id);
CREATE INDEX idx_policy_log_decision ON policy_decision_logs(decision);
CREATE INDEX idx_policy_log_timestamp ON policy_decision_logs(timestamp);
CREATE INDEX idx_policy_log_dataset ON policy_decision_logs(dataset_id);
CREATE INDEX idx_policy_log_purpose ON policy_decision_logs(purpose);

-- Index for denied decisions (for violation reporting)
CREATE INDEX idx_policy_log_denied ON policy_decision_logs(timestamp, decision) WHERE decision = FALSE;
