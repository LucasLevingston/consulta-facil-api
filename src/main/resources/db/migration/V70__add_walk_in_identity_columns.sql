-- CPF of walk-in records stays out of the unique users.cpf; existing rows are not changed.
ALTER TABLE users ADD COLUMN walk_in_cpf VARCHAR(14);
CREATE INDEX idx_users_walk_in_cpf ON users (walk_in_cpf);

-- Who confirmed the identity document before a walk-in was linked to an account.
ALTER TABLE appointments ADD COLUMN identity_verified_by VARCHAR(36);
