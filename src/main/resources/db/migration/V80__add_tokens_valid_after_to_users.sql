-- Access tokens issued at or before this instant are rejected (set on password reset).
-- Existing rows keep NULL, so no token that was valid before this migration stops working.
ALTER TABLE users ADD COLUMN tokens_valid_after TIMESTAMP;
