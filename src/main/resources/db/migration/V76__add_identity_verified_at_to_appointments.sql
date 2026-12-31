-- When the server matched the patient's CPF and birth date before a walk-in was linked to an account.
-- identity_verified_by (V70) keeps who ran that check; existing rows keep NULL and no data is rewritten.
ALTER TABLE appointments ADD COLUMN identity_verified_at TIMESTAMP;
