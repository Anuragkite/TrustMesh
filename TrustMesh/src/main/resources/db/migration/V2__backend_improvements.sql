-- V2: Backend security, identity, lifecycle, collaboration, evidence, and alert improvements

-- 1. Add immutable TM code to freelancers
ALTER TABLE freelancers ADD COLUMN IF NOT EXISTS tm_code VARCHAR(32) UNIQUE;
CREATE INDEX IF NOT EXISTS idx_freelancers_tm_code ON freelancers(tm_code);

-- 2. Add proposal expiration and acceptance timestamps to contracts
ALTER TABLE contracts ALTER COLUMN status TYPE VARCHAR(25);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS accepted_at TIMESTAMPTZ;

-- 3. Create contract_collaborators table for freelancer collaboration
CREATE TABLE IF NOT EXISTS contract_collaborators (
    id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id),
    requester_id BIGINT NOT NULL REFERENCES freelancers(freelancer_id),
    collaborator_id BIGINT NOT NULL REFERENCES freelancers(freelancer_id),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (contract_id, collaborator_id)
);

-- 4. Associate evidence with milestones and invoices
ALTER TABLE evidence ADD COLUMN IF NOT EXISTS milestone_id BIGINT REFERENCES milestones(milestone_id);
ALTER TABLE evidence ADD COLUMN IF NOT EXISTS invoice_id BIGINT REFERENCES invoices(invoice_id);

-- 5. Extend alerts to both clients and freelancers
ALTER TABLE alerts ALTER COLUMN freelancer_id DROP NOT NULL;
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS client_id BIGINT REFERENCES clients(client_id);
