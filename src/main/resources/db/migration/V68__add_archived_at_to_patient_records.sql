-- Vaccines, documents and dependents are no longer removed: they are archived (hidden) and kept.
ALTER TABLE patient_vaccines ADD COLUMN archived_at TIMESTAMP;
ALTER TABLE patient_documents ADD COLUMN archived_at TIMESTAMP;
ALTER TABLE dependents ADD COLUMN archived_at TIMESTAMP;
