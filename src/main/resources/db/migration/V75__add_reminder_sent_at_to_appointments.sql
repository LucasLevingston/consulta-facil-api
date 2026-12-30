-- Set when the reminder for this appointment is claimed, so only one instance sends it.
-- Existing rows keep NULL; the column is nullable and no data is rewritten.
ALTER TABLE appointments ADD COLUMN reminder_sent_at TIMESTAMP;
