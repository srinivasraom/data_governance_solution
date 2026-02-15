-- V5: Create visits table
-- Dataset: DS-002 (PHI, HIGH sensitivity)

CREATE TABLE visits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id UUID NOT NULL REFERENCES patients(id),
    visit_date DATE NOT NULL,
    department_id UUID NOT NULL REFERENCES departments(id),
    doctor_id UUID NOT NULL REFERENCES doctors(id),
    notes TEXT,
    purpose VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),

    CONSTRAINT chk_purpose CHECK (purpose IN ('REGISTRATION', 'TREATMENT', 'BILLING', 'AUDIT', 'EMERGENCY'))
);

-- Indexes for visit lookups
CREATE INDEX idx_visits_patient ON visits(patient_id);
CREATE INDEX idx_visits_department ON visits(department_id);
CREATE INDEX idx_visits_doctor ON visits(doctor_id);
CREATE INDEX idx_visits_date ON visits(visit_date);
CREATE INDEX idx_visits_purpose ON visits(purpose);
CREATE INDEX idx_visits_created_by ON visits(created_by);

-- Apply updated_at trigger
CREATE TRIGGER update_visits_updated_at
    BEFORE UPDATE ON visits
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();
