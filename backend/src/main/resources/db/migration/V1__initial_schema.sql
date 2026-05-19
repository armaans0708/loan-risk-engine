-- Flyway Migration V1: Initial Schema
-- Loan Eligibility & Risk Scoring Engine

-- Enable UUID generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ─────────────────────────────────────────────
-- USERS
-- ─────────────────────────────────────────────
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    role VARCHAR(30) NOT NULL CHECK (role IN ('LOAN_OFFICER','MANAGER','ADMIN')),
    branch_code VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ─────────────────────────────────────────────
-- APPLICANTS
-- ─────────────────────────────────────────────
CREATE TABLE applicants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name VARCHAR(255) NOT NULL,
    date_of_birth DATE NOT NULL,
    pan_number VARCHAR(10) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    phone VARCHAR(15) NOT NULL,
    address_line1 VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    pincode VARCHAR(6),
    employment_type VARCHAR(50) NOT NULL CHECK (employment_type IN ('SALARIED','SELF_EMPLOYED','BUSINESS')),
    employer_name VARCHAR(255),
    monthly_income NUMERIC(15,2) NOT NULL CHECK (monthly_income > 0),
    years_employed NUMERIC(4,1) DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_applicants_pan ON applicants(pan_number);
CREATE INDEX idx_applicants_email ON applicants(email);

-- ─────────────────────────────────────────────
-- CREDIT PROFILES
-- ─────────────────────────────────────────────
CREATE TABLE credit_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    applicant_id UUID NOT NULL REFERENCES applicants(id) ON DELETE CASCADE,
    credit_score INTEGER NOT NULL CHECK (credit_score BETWEEN 300 AND 900),
    bureau_name VARCHAR(50) NOT NULL DEFAULT 'CIBIL',
    report_date DATE NOT NULL DEFAULT CURRENT_DATE,
    total_accounts INTEGER DEFAULT 0,
    active_accounts INTEGER DEFAULT 0,
    delinquent_accounts INTEGER DEFAULT 0,
    total_outstanding_debt NUMERIC(15,2) DEFAULT 0,
    credit_utilization_pct NUMERIC(5,2) DEFAULT 0 CHECK (credit_utilization_pct BETWEEN 0 AND 100),
    dpd_30 INTEGER DEFAULT 0,
    dpd_60 INTEGER DEFAULT 0,
    dpd_90 INTEGER DEFAULT 0,
    enquiries_6months INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_credit_profiles_applicant ON credit_profiles(applicant_id);

-- ─────────────────────────────────────────────
-- LOAN APPLICATIONS
-- ─────────────────────────────────────────────
CREATE SEQUENCE loan_application_seq START 1;

CREATE TABLE loan_applications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_number VARCHAR(25) UNIQUE NOT NULL,
    applicant_id UUID NOT NULL REFERENCES applicants(id),
    loan_type VARCHAR(50) NOT NULL CHECK (loan_type IN ('PERSONAL','HOME','AUTO','BUSINESS','EDUCATION')),
    requested_amount NUMERIC(15,2) NOT NULL CHECK (requested_amount > 0),
    requested_tenure_months INTEGER NOT NULL CHECK (requested_tenure_months BETWEEN 6 AND 360),
    purpose TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED'
        CHECK (status IN ('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','DISBURSED')),
    assigned_officer_id UUID REFERENCES users(id),
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_at TIMESTAMPTZ,
    decided_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_applications_applicant ON loan_applications(applicant_id);
CREATE INDEX idx_applications_status ON loan_applications(status);
CREATE INDEX idx_applications_submitted_at ON loan_applications(submitted_at DESC);

-- ─────────────────────────────────────────────
-- EXISTING LIABILITIES
-- ─────────────────────────────────────────────
CREATE TABLE existing_liabilities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    applicant_id UUID NOT NULL REFERENCES applicants(id) ON DELETE CASCADE,
    liability_type VARCHAR(50) NOT NULL
        CHECK (liability_type IN ('HOME_LOAN','CAR_LOAN','PERSONAL_LOAN','CREDIT_CARD','OTHER')),
    lender_name VARCHAR(255),
    outstanding_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    monthly_emi NUMERIC(10,2) NOT NULL DEFAULT 0,
    remaining_tenure_months INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_liabilities_applicant ON existing_liabilities(applicant_id);

-- ─────────────────────────────────────────────
-- RISK SCORES
-- ─────────────────────────────────────────────
CREATE TABLE risk_scores (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL REFERENCES loan_applications(id) ON DELETE CASCADE,
    model_version VARCHAR(20) NOT NULL DEFAULT 'v1.0',
    risk_score NUMERIC(6,4) NOT NULL CHECK (risk_score BETWEEN 0 AND 1),
    risk_band VARCHAR(20) NOT NULL CHECK (risk_band IN ('LOW','MEDIUM','HIGH','VERY_HIGH')),
    recommendation VARCHAR(20) NOT NULL CHECK (recommendation IN ('APPROVE','REVIEW','REJECT')),
    approved_amount NUMERIC(15,2),
    approved_tenure_months INTEGER,
    interest_rate_pct NUMERIC(5,2),
    feature_contributions JSONB,
    rule_flags JSONB,
    scored_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (application_id, model_version)
);
CREATE INDEX idx_risk_scores_application ON risk_scores(application_id);
CREATE INDEX idx_risk_scores_recommendation ON risk_scores(recommendation);
CREATE INDEX idx_risk_scores_band ON risk_scores(risk_band);

-- ─────────────────────────────────────────────
-- DECISIONS
-- ─────────────────────────────────────────────
CREATE TABLE decisions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL REFERENCES loan_applications(id) ON DELETE CASCADE,
    decision_type VARCHAR(30) NOT NULL CHECK (decision_type IN ('SYSTEM','MANUAL_OVERRIDE','ESCALATION')),
    decision VARCHAR(20) NOT NULL CHECK (decision IN ('APPROVE','REJECT','REQUEST_MORE_INFO')),
    decided_by UUID REFERENCES users(id),
    decision_reason TEXT,
    override_reason TEXT,
    risk_score_id UUID REFERENCES risk_scores(id),
    decided_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_decisions_application ON decisions(application_id);
CREATE INDEX idx_decisions_decided_at ON decisions(decided_at DESC);

-- ─────────────────────────────────────────────
-- AUDIT LOG
-- ─────────────────────────────────────────────
CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    changed_by UUID,
    changed_by_role VARCHAR(50),
    old_values JSONB,
    new_values JSONB,
    ip_address VARCHAR(45),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_created_at ON audit_log(created_at DESC);
