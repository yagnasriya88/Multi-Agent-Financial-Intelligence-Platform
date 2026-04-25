-- ═══════════════════════════════════════════════════
-- V1: Initial schema for Financial Intelligence Platform
-- ═══════════════════════════════════════════════════

-- Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ─── Users ───────────────────────────────────────
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'ANALYST',
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- ─── Documents ───────────────────────────────────
CREATE TABLE documents (
    id                UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    filename          VARCHAR(500) NOT NULL,
    original_filename VARCHAR(500) NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    file_hash         VARCHAR(64)  NOT NULL UNIQUE,
    ticker            VARCHAR(20),
    file_size         BIGINT       NOT NULL,
    minio_bucket      VARCHAR(255) NOT NULL,
    minio_key         VARCHAR(500) NOT NULL,
    uploaded_by       UUID         REFERENCES users(id),
    uploaded_at       TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_documents_ticker ON documents(ticker);
CREATE INDEX idx_documents_hash ON documents(file_hash);

-- ─── Ingestion Jobs ─────────────────────────────
CREATE TABLE ingestion_jobs (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    document_id     UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message   TEXT,
    chunks_created  INTEGER DEFAULT 0,
    started_at      TIMESTAMP WITH TIME ZONE,
    completed_at    TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_ingestion_jobs_status ON ingestion_jobs(status);
CREATE INDEX idx_ingestion_jobs_document ON ingestion_jobs(document_id);

-- ─── Document Chunks (with vector embeddings) ──
CREATE TABLE document_chunks (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    document_id     UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    content         TEXT NOT NULL,
    embedding       vector(1536),
    page_number     INTEGER,
    section         VARCHAR(500),
    chunk_index     INTEGER NOT NULL,
    token_count     INTEGER,
    metadata        JSONB DEFAULT '{}',
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_chunks_document ON document_chunks(document_id);
CREATE INDEX idx_chunks_embedding ON document_chunks
    USING hnsw (embedding vector_cosine_ops);

-- ─── Chat Sessions ──────────────────────────────
CREATE TABLE chat_sessions (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title       VARCHAR(500) DEFAULT 'New Conversation',
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_sessions_user ON chat_sessions(user_id);

-- ─── Chat Messages ──────────────────────────────
CREATE TABLE chat_messages (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    session_id  UUID NOT NULL REFERENCES chat_sessions(id) ON DELETE CASCADE,
    role        VARCHAR(20) NOT NULL,
    content     TEXT NOT NULL,
    trace_id    UUID,
    citations   JSONB DEFAULT '[]',
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_messages_session ON chat_messages(session_id);
CREATE INDEX idx_messages_trace ON chat_messages(trace_id);

-- ─── Agent Traces ───────────────────────────────
CREATE TABLE agent_traces (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    query_id    UUID NOT NULL,
    trace_id    UUID NOT NULL,
    agent_name  VARCHAR(100) NOT NULL,
    step_order  INTEGER NOT NULL,
    action      VARCHAR(200) NOT NULL,
    tool_name   VARCHAR(200),
    tool_input  TEXT,
    tool_output TEXT,
    latency_ms  BIGINT,
    token_count INTEGER,
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_traces_query ON agent_traces(query_id);
CREATE INDEX idx_traces_trace ON agent_traces(trace_id);

-- ─── Alert Rules ────────────────────────────────
CREATE TABLE alert_rules (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(500) NOT NULL,
    description TEXT,
    condition   JSONB NOT NULL,
    active      BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

CREATE INDEX idx_alert_rules_user ON alert_rules(user_id);

-- ─── Alerts ─────────────────────────────────────
CREATE TABLE alerts (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    rule_id         UUID NOT NULL REFERENCES alert_rules(id) ON DELETE CASCADE,
    evidence        JSONB NOT NULL DEFAULT '{}',
    triggered_at    TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    read            BOOLEAN DEFAULT FALSE
);

CREATE INDEX idx_alerts_rule ON alerts(rule_id);
CREATE INDEX idx_alerts_read ON alerts(read);

-- ─── Seed admin user (password: admin123) ───────
INSERT INTO users (username, email, password_hash, role)
VALUES ('admin', 'admin@finai.com',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
        'ADMIN');
