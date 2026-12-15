-- ============================================================
-- Fintech Wallet API - Esquema inicial (PostgreSQL)
-- ============================================================

-- 1. Usuarios
CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'))
);

-- 2. Wallets
CREATE TABLE wallets (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT         NOT NULL,
    cvu        CHAR(22)       NOT NULL UNIQUE,
    alias      VARCHAR(60)    UNIQUE,
    currency   VARCHAR(3)     NOT NULL,
    balance    NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    status     VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_wallets_user      FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_wallets_balance  CHECK (balance >= 0),
    CONSTRAINT chk_wallets_currency CHECK (currency IN ('ARS', 'USD')),
    CONSTRAINT chk_wallets_status   CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED'))
);

CREATE INDEX idx_wallets_user_id ON wallets (user_id);

-- 3. Límites de cuenta (1 a 1 con wallets)
CREATE TABLE account_limits (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    wallet_id       BIGINT         NOT NULL UNIQUE,
    daily_limit     NUMERIC(19, 4) NOT NULL,
    single_tx_limit NUMERIC(19, 4),
    used_today      NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    limit_date      DATE           NOT NULL DEFAULT CURRENT_DATE,

    CONSTRAINT fk_limits_wallet       FOREIGN KEY (wallet_id) REFERENCES wallets (id) ON DELETE RESTRICT,
    CONSTRAINT chk_limits_daily       CHECK (daily_limit > 0),
    CONSTRAINT chk_limits_used_today  CHECK (used_today >= 0),
    CONSTRAINT chk_limits_single_tx   CHECK (
        single_tx_limit IS NULL OR (single_tx_limit > 0 AND single_tx_limit <= daily_limit)
    )
);

-- 4. Transferencias
CREATE TABLE transfers (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idempotency_key       VARCHAR(100)   NOT NULL UNIQUE,
    source_wallet_id      BIGINT         NOT NULL,
    destination_wallet_id BIGINT         NOT NULL,
    amount                NUMERIC(19, 4) NOT NULL,
    currency              VARCHAR(3)     NOT NULL,
    status                VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    failure_reason        VARCHAR(255),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_transfers_source      FOREIGN KEY (source_wallet_id) REFERENCES wallets (id) ON DELETE RESTRICT,
    CONSTRAINT fk_transfers_destination FOREIGN KEY (destination_wallet_id) REFERENCES wallets (id) ON DELETE RESTRICT,
    CONSTRAINT chk_transfers_diff_wallets CHECK (source_wallet_id <> destination_wallet_id),
    CONSTRAINT chk_transfers_amount     CHECK (amount > 0),
    CONSTRAINT chk_transfers_currency   CHECK (currency IN ('ARS', 'USD')),
    CONSTRAINT chk_transfers_status     CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED', 'REVERSED'))
);

CREATE INDEX idx_transfers_source_wallet      ON transfers (source_wallet_id);
CREATE INDEX idx_transfers_destination_wallet ON transfers (destination_wallet_id);
CREATE INDEX idx_transfers_status             ON transfers (status);

-- 5. Libro contable inmutable (partida doble)
CREATE TABLE ledger_entries (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transfer_id   BIGINT         NOT NULL,
    wallet_id     BIGINT         NOT NULL,
    entry_type    VARCHAR(10)    NOT NULL,
    amount        NUMERIC(19, 4) NOT NULL,
    balance_after NUMERIC(19, 4) NOT NULL,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_ledger_transfer         FOREIGN KEY (transfer_id) REFERENCES transfers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ledger_wallet           FOREIGN KEY (wallet_id) REFERENCES wallets (id) ON DELETE RESTRICT,
    CONSTRAINT uq_ledger_transfer_wallet_type UNIQUE (transfer_id, wallet_id, entry_type),
    CONSTRAINT chk_ledger_entry_type      CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT chk_ledger_amount          CHECK (amount > 0),
    CONSTRAINT chk_ledger_balance_after   CHECK (balance_after >= 0)
);

CREATE INDEX idx_ledger_wallet_created_at ON ledger_entries (wallet_id, created_at);
CREATE INDEX idx_ledger_transfer_id       ON ledger_entries (transfer_id);

-- ============================================================
-- Blindaje de inmutabilidad para ledger_entries
-- ============================================================
CREATE OR REPLACE FUNCTION prevent_ledger_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'ledger_entries es inmutable: no se permite % sobre asientos contables', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ledger_entries_immutable
    BEFORE UPDATE OR DELETE ON ledger_entries
    FOR EACH ROW
    EXECUTE FUNCTION prevent_ledger_modification();