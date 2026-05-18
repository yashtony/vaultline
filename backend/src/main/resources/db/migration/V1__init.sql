-- Vaultline initial schema
-- Designed for PostgreSQL; works with H2 in PostgreSQL compatibility mode for tests.

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    role            VARCHAR(32)  NOT NULL DEFAULT 'USER',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_email ON users (email);

CREATE TABLE accounts (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users (id),
    account_number  VARCHAR(20)  NOT NULL UNIQUE,
    account_type    VARCHAR(32)  NOT NULL,           -- CHECKING / SAVINGS
    balance_minor   BIGINT       NOT NULL DEFAULT 0, -- amount stored in minor units (cents) to avoid floating-point error
    currency        VARCHAR(3)   NOT NULL DEFAULT 'USD',
    version         BIGINT       NOT NULL DEFAULT 0, -- for optimistic locking on read paths
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_accounts_user_id ON accounts (user_id);

CREATE TABLE transactions (
    id                  BIGSERIAL PRIMARY KEY,
    account_id          BIGINT       NOT NULL REFERENCES accounts (id),
    counterparty_id     BIGINT       REFERENCES accounts (id), -- nullable for external (deposit/withdraw)
    type                VARCHAR(32)  NOT NULL,                  -- DEBIT / CREDIT
    category            VARCHAR(64),
    description         VARCHAR(255),
    amount_minor        BIGINT       NOT NULL,
    balance_after_minor BIGINT       NOT NULL,
    currency            VARCHAR(3)   NOT NULL DEFAULT 'USD',
    reference           VARCHAR(64),                            -- correlation id for transfer pairs
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_transactions_account_id_created_at ON transactions (account_id, created_at DESC);
CREATE INDEX idx_transactions_reference            ON transactions (reference);

-- Tracks idempotency keys submitted with transfer requests so that
-- the same (user_id, idempotency_key) cannot result in a double debit.
CREATE TABLE transfer_idempotency (
    idempotency_key  VARCHAR(128) NOT NULL,
    user_id          BIGINT       NOT NULL REFERENCES users (id),
    transfer_ref     VARCHAR(64)  NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (idempotency_key, user_id)
);
