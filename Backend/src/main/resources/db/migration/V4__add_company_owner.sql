-- Existing companies have no verifiable owner; do not assign them to an account.
ALTER TABLE companies
    ADD COLUMN owner_id BINARY(16) NULL,
    ADD INDEX idx_companies_owner_name (owner_id, company_name);
