-- 1. Clients
CREATE TABLE clients (
    client_id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    company_name VARCHAR(160),
    tm_code VARCHAR(32) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_client_tm_code CHECK (tm_code ~ '^TM-[0-9]{8}$')
);

CREATE INDEX idx_clients_email ON clients(email);
CREATE INDEX idx_clients_tm_code ON clients(tm_code);

-- 2. Freelancers
CREATE TABLE freelancers (
    freelancer_id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    skills TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_freelancers_email ON freelancers(email);

-- 3. Contracts
CREATE TABLE contracts (
    contract_id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients(client_id) ON DELETE RESTRICT,
    freelancer_id BIGINT NOT NULL REFERENCES freelancers(freelancer_id) ON DELETE RESTRICT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    total_amount NUMERIC(12, 2) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    testing_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    production_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    outcome_status VARCHAR(20) NOT NULL DEFAULT 'NONE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_contract_dates CHECK (start_date <= end_date),
    CONSTRAINT chk_contract_amount CHECK (total_amount > 0)
);

CREATE INDEX idx_contracts_client ON contracts(client_id);
CREATE INDEX idx_contracts_freelancer ON contracts(freelancer_id);
CREATE INDEX idx_contracts_status ON contracts(status);
CREATE INDEX idx_contracts_outcome ON contracts(outcome_status);

-- 4. Milestones
CREATE TABLE milestones (
    milestone_id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    due_date DATE NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_milestone_amount CHECK (amount > 0)
);

CREATE INDEX idx_milestones_contract ON milestones(contract_id);
CREATE INDEX idx_milestones_status ON milestones(status);

-- 5. Invoices
CREATE TABLE invoices (
    invoice_id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id) ON DELETE RESTRICT,
    milestone_id BIGINT NOT NULL UNIQUE REFERENCES milestones(milestone_id) ON DELETE RESTRICT,
    amount NUMERIC(12, 2) NOT NULL,
    due_date DATE NOT NULL,
    paid_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_invoice_amount CHECK (amount > 0)
);

CREATE INDEX idx_invoices_contract ON invoices(contract_id);
CREATE INDEX idx_invoices_due_date ON invoices(due_date);
CREATE INDEX idx_invoices_status ON invoices(status);

-- 6. Evidence
CREATE TABLE evidence (
    evidence_id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    file_url VARCHAR(1024) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_evidence_contract ON evidence(contract_id);

-- 7. Alerts
CREATE TABLE alerts (
    alert_id BIGSERIAL PRIMARY KEY,
    freelancer_id BIGINT NOT NULL REFERENCES freelancers(freelancer_id) ON DELETE CASCADE,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id) ON DELETE CASCADE,
    message VARCHAR(500) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_alerts_freelancer ON alerts(freelancer_id);
CREATE INDEX idx_alerts_read ON alerts(is_read);

-- 8. Activity Log
CREATE TABLE activity_log (
    log_id BIGSERIAL PRIMARY KEY,
    contract_id BIGINT NOT NULL REFERENCES contracts(contract_id) ON DELETE CASCADE,
    actor_type VARCHAR(20) NOT NULL,
    actor_id BIGINT,
    action VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_activity_log_contract ON activity_log(contract_id);
CREATE INDEX idx_activity_log_created ON activity_log(created_at);