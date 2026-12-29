-- Appointments are no longer removed: anamnesis, clinical notes and prescriptions hang from them.
ALTER TABLE appointments ADD COLUMN archived_at TIMESTAMP;
