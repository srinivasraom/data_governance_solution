-- V10: Add pg_trgm extension for fuzzy text search

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Create trigram indexes for patient search
CREATE INDEX idx_patients_name_trgm ON patients USING gin (full_name gin_trgm_ops);
CREATE INDEX idx_patients_phone_trgm ON patients USING gin (phone gin_trgm_ops);
