-- V3: Create doctors table
-- Dataset: DS-005 (REFERENCE, LOW sensitivity)

CREATE TABLE doctors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    department_id UUID NOT NULL REFERENCES departments(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for active doctors and department lookup
CREATE INDEX idx_doctors_active ON doctors(active);
CREATE INDEX idx_doctors_department ON doctors(department_id);

-- Apply updated_at trigger
CREATE TRIGGER update_doctors_updated_at
    BEFORE UPDATE ON doctors
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Add foreign key from users to departments (deferred from V1)
ALTER TABLE users
ADD CONSTRAINT fk_users_department
FOREIGN KEY (department_id) REFERENCES departments(id);
